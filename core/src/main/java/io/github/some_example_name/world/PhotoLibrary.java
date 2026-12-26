package io.github.some_example_name.world;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.utils.Array;

import java.nio.ByteBuffer;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * Fotografias de superfícies, árvores e céus de verdade, preparadas por {@code tools/materiais/importar_materiais.py}.
 * Cada superfície guarda quanto o ponto se afasta da cor média da foto (cinza médio é "igual") e, no canal alfa, o
 * relevo. O shader multiplica a cor da cena por ela: a cor do clube continua mandando e, enquanto a foto não chega ou
 * se o arquivo faltar, a cena é a mesma, só que lisa.
 */
public final class PhotoLibrary {
    static final String FOLDER = "materiais/";
    /** Unidades de textura; de 0 a 6 são da {@link SceneCanvas}. */
    static final int LAWN = 7, MEADOW = 8, CONCRETE = 9, BRICK = 10, ROAD = 11, SOIL = 12, ROCK = 13, TREES = 14, GRAIN = 15;
    private static final int FIRST = LAWN;
    /** Na ordem das unidades. O último junta quatro fotos em tons de cinza: reboco, telha, tecido e couro. */
    private static final String[] NAMES = {"gramado", "campo", "concreto", "tijolo", "asfalto", "terra", "rocha", "arvores", "miudezas"};
    private static final String[] UNIFORMS = {"u_lawn", "u_meadow", "u_concrete", "u_brick", "u_road", "u_soil", "u_rock", "u_trees", "u_grain"};
    /** Céus de dia e de noite; o jogo escolhe um pela semente. */
    private static final String[] DAYS = {"ceu_claro", "ceu_nuvens", "ceu_encoberto"}, NIGHTS = {"ceu_noite"};
    private static final int OVERCAST = 2;

    private static final class Photo {
        final String name;
        /** Superfície que se repete; as outras são recortes e céus. */
        final boolean tiles;
        volatile Pixmap ready;
        /** Já foi lida, ou não existe. */
        volatile boolean done;
        Texture texture;
        boolean asked;

        Photo(String name, boolean tiles) { this.name = name; this.tiles = tiles; }
    }

    /** Uma árvore da folha de recortes: a espécie e as medidas do quadro em relação à altura dela. */
    static final class Tree {
        final int kind, row;
        final float side, center;

        Tree(int kind, int row, float side, float center) { this.kind = kind; this.row = row; this.side = side; this.center = center; }
    }

    private static final Photo[] PHOTOS = new Photo[NAMES.length], SKIES = new Photo[DAYS.length + NIGHTS.length];
    private static final ConcurrentLinkedQueue<Photo> QUEUE = new ConcurrentLinkedQueue<>();
    private static Thread reader;
    private static Texture neutral, nothing;
    private static Array<Tree> trees;
    private static int arrivals, received;
    private static long frame = -1L;
    private static Object context;

    static {
        for (int i = 0; i < NAMES.length; i++) PHOTOS[i] = new Photo(NAMES[i], i + FIRST != TREES);
        for (int i = 0; i < SKIES.length; i++) SKIES[i] = new Photo(i < DAYS.length ? DAYS[i] : NIGHTS[i - DAYS.length], false);
    }

    private PhotoLibrary() { }

    /** Texturas de uma janela que fechou não valem na seguinte. */
    private static void renew() {
        if (context == Gdx.graphics) return;
        context = Gdx.graphics;
        for (Photo[] group : new Photo[][]{PHOTOS, SKIES}) for (Photo photo : group) {
            photo.texture = null;
            if (photo.ready == null) photo.asked = photo.done = false;
        }
        neutral = nothing = null;
        frame = -1L;
    }

    /** Liga as fotos nas unidades delas, enviando à placa no máximo uma nova por quadro. */
    static void bind(boolean scenery) {
        renew();
        Gdx.gl20.glActiveTexture(GL20.GL_TEXTURE0 + FIRST); // criar uma textura a liga na unidade ativa: que não seja a do escudo
        if (neutral == null) { neutral = flat(0x80808080); nothing = flat(0); }
        upload();
        for (int i = 0; i < PHOTOS.length; i++) {
            if (scenery || i + FIRST == GRAIN) ask(PHOTOS[i]);
            Texture texture = PHOTOS[i].texture;
            (texture != null ? texture : i + FIRST == TREES ? nothing : neutral).bind(i + FIRST);
        }
        Gdx.gl20.glActiveTexture(GL20.GL_TEXTURE0);
    }

    /** Recebe a próxima foto pronta e diz quantas já chegaram: quem desenha uma vez só refaz o quadro quando isso muda. */
    static int receive() { renew(); upload(); return received; }

    /** A trama do tecido e o grão do couro já estão na placa, ou não virão. */
    static boolean isClothReady() {
        if (Gdx.gl20 == null) return true;
        renew();
        Photo cloth = PHOTOS[GRAIN - FIRST];
        ask(cloth);
        if (cloth.texture == null) upload();
        return cloth.texture != null || cloth.done && cloth.ready == null;
    }

    static void units(com.badlogic.gdx.graphics.glutils.ShaderProgram program) {
        for (int i = 0; i < UNIFORMS.length; i++) SceneCanvas.unit(program, UNIFORMS[i], i + FIRST);
    }

    /** Céu fotografado para a semente dada, ou nulo enquanto não houver. */
    static Texture sky(boolean night, int seed) {
        Photo photo = SKIES[night ? DAYS.length + Math.floorMod(seed, NIGHTS.length) : Math.floorMod(seed, DAYS.length)];
        ask(photo);
        return photo.texture;
    }

    /** Quanto as nuvens do céu escolhido encobrem o sol, de 0 a 1. */
    static float veil(boolean night, int seed) {
        return !night && Math.floorMod(seed, DAYS.length) == OVERCAST && SKIES[OVERCAST].texture != null ? .72f : 0f;
    }

    /** Muda quando chega uma foto que altera sombras já desenhadas: a das árvores. */
    static int arrivals() { return arrivals; }

    /** Árvores disponíveis; vazio quando a folha não está nos arquivos e as copas são modeladas. */
    static synchronized Array<Tree> trees() {
        if (trees != null) return trees;
        trees = new Array<>();
        try {
            FileHandle list = Gdx.files == null ? null : Gdx.files.internal(FOLDER + "arvores.txt");
            if (list == null || !list.exists() || !file("arvores").exists() || !file("arvores_a").exists()) return trees;
            for (String line : list.readString("UTF-8").split("\\r?\\n")) {
                String[] part = line.trim().split("\\s+");
                if (part.length < 5 || part[0].startsWith("#")) continue;
                trees.add(new Tree(Integer.parseInt(part[1]), Integer.parseInt(part[0]), Float.parseFloat(part[2]), Float.parseFloat(part[3])));
            }
        } catch (RuntimeException problem) {
            Gdx.app.error("PhotoLibrary", "Lista de árvores ilegível", problem);
            trees.clear();
        }
        return trees;
    }

    /** Libera a memória de vídeo quando o jogo fecha. */
    public static void dispose() {
        for (Photo[] group : new Photo[][]{PHOTOS, SKIES}) for (Photo photo : group) {
            if (photo.texture != null) photo.texture.dispose();
            photo.texture = null;
            photo.asked = photo.done = false;
        }
        if (neutral != null) { neutral.dispose(); nothing.dispose(); }
        neutral = nothing = null;
    }

    /**
     * Claridade de uma superfície reduzida a {@code side} pontos de lado, em relação à média (1 é "igual"), para as
     * texturas pintadas ponto a ponto. Nulo quando a foto não está nos arquivos.
     */
    public static float[] shade(String name, int side) {
        try {
            FileHandle color = Gdx.files == null ? null : file(name);
            if (color == null || !color.exists()) return null;
            Pixmap photo = new Pixmap(color);
            int step = photo.getWidth() / side, bytes = photo.getFormat() == Pixmap.Format.RGBA8888 ? 4 : 3;
            ByteBuffer pixels = photo.getPixels();
            byte[] row = new byte[photo.getWidth() * bytes];
            float[] shade = new float[side * side];
            for (int y = 0; y < side * step; y++) {
                pixels.position(y * row.length);
                pixels.get(row);
                for (int x = 0; x < side * step; x++) {
                    int at = x * bytes;
                    shade[y / step * side + x / step] += ((row[at] & 0xff) * .3f + (row[at + 1] & 0xff) * .59f + (row[at + 2] & 0xff) * .11f) / (128f * step * step);
                }
            }
            pixels.position(0);
            photo.dispose();
            return shade;
        } catch (RuntimeException problem) {
            Gdx.app.error("PhotoLibrary", "Foto ilegível: " + name, problem);
            return null;
        }
    }

    private static FileHandle file(String name) { return Gdx.files.internal(FOLDER + name + ".jpg"); }

    private static Texture flat(int color) {
        Pixmap pixel = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        pixel.setBlending(Pixmap.Blending.None);
        pixel.drawPixel(0, 0, color);
        Texture texture = new Texture(pixel);
        pixel.dispose();
        return texture;
    }

    private static void ask(Photo photo) {
        if (photo.asked) return;
        photo.asked = true;
        QUEUE.add(photo);
        if (reader != null && reader.isAlive()) return;
        reader = new Thread(PhotoLibrary::read, "Fotografias");
        reader.setDaemon(true);
        reader.setPriority(Thread.MIN_PRIORITY + 1);
        reader.start();
    }

    private static void read() {
        long idle = System.currentTimeMillis();
        while (System.currentTimeMillis() - idle < 2000L) {
            Photo photo = QUEUE.poll();
            if (photo == null) {
                try { Thread.sleep(15L); } catch (InterruptedException stop) { return; }
                continue;
            }
            try {
                FileHandle color = file(photo.name);
                if (color.exists()) photo.ready = join(new Pixmap(color), file(photo.name + "_a"));
            } catch (RuntimeException problem) {
                Gdx.app.error("PhotoLibrary", "Foto ilegível: " + photo.name, problem);
            }
            photo.done = true;
            idle = System.currentTimeMillis();
        }
    }

    /** O JPEG não tem alfa: o relevo, ou o recorte, vem num segundo arquivo em tons de cinza. */
    private static Pixmap join(Pixmap color, FileHandle second) {
        if (!second.exists()) return color;
        Pixmap alpha = new Pixmap(second);
        int width = color.getWidth(), height = color.getHeight();
        Pixmap both = new Pixmap(width, height, Pixmap.Format.RGBA8888);
        ByteBuffer from = color.getPixels(), extra = alpha.getPixels(), into = both.getPixels();
        int step = color.getFormat() == Pixmap.Format.RGBA8888 ? 4 : 3, skip = extra.capacity() / (width * height);
        byte[] a = new byte[width * step], b = new byte[width * skip], row = new byte[width * 4];
        for (int y = 0; y < height; y++) {
            from.position(y * a.length); from.get(a);
            extra.position(y * b.length); extra.get(b);
            for (int x = 0; x < width; x++) {
                row[x * 4] = a[x * step]; row[x * 4 + 1] = a[x * step + 1]; row[x * 4 + 2] = a[x * step + 2];
                row[x * 4 + 3] = b[x * skip];
            }
            into.position(y * row.length); into.put(row);
        }
        from.position(0); extra.position(0); into.position(0);
        color.dispose();
        alpha.dispose();
        return both;
    }

    private static void upload() {
        if (Gdx.graphics.getFrameId() == frame) return;
        for (Photo[] group : new Photo[][]{PHOTOS, SKIES}) for (Photo photo : group) {
            Pixmap ready = photo.ready;
            if (ready == null) continue;
            frame = Gdx.graphics.getFrameId();
            Gdx.gl20.glActiveTexture(GL20.GL_TEXTURE0 + FIRST);
            boolean trees = photo == PHOTOS[TREES - FIRST], sky = group == SKIES;
            photo.texture = new Texture(ready, !sky);
            photo.ready = null;
            ready.dispose();
            received++;
            photo.texture.setFilter(sky ? Texture.TextureFilter.Linear : Texture.TextureFilter.MipMapLinearLinear, Texture.TextureFilter.Linear);
            photo.texture.setWrap(trees ? Texture.TextureWrap.ClampToEdge : Texture.TextureWrap.Repeat, photo.tiles ? Texture.TextureWrap.Repeat : Texture.TextureWrap.ClampToEdge);
            if (photo.tiles) photo.texture.setAnisotropicFilter(8f);
            if (trees) {
                photo.texture.bind();
                Gdx.gl20.glTexParameteri(GL20.GL_TEXTURE_2D, 0x813D /* GL_TEXTURE_MAX_LEVEL */, 4); // menores que isso, os recortes vizinhos se misturam
                arrivals++;
            }
            Gdx.gl20.glActiveTexture(GL20.GL_TEXTURE0);
            return;
        }
    }
}
