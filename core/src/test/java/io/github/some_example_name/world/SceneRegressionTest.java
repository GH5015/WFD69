package io.github.some_example_name.world;

/** As maquetes precisam acompanhar os números do clube: capacidade, obra e nível das estruturas. */
public final class SceneRegressionTest {
    public static void main(String[] args) {
        int previousTiers = 0, previousSeats = 0;
        for (int capacity = 5_000; capacity <= 100_000; capacity += 2_500) {
            int seats = StadiumScene.modelledSeats(capacity), tiers = StadiumScene.tiers(capacity);
            require(seats <= capacity + 1 && seats >= capacity - 700, capacity + " lugares desenhados como " + seats);
            require(seats >= previousSeats && tiers >= previousTiers, "Estádio encolheu em " + capacity);
            previousSeats = seats; previousTiers = tiers;
        }
        require(StadiumScene.tiers(25_000) == 1 && StadiumScene.tiers(50_000) == 2 && StadiumScene.tiers(80_000) == 3, "Anéis fora do porte do estádio");

        for (int season : new int[]{1969, 1986, 2010}) for (int capacity : new int[]{5_000, 30_000, 47_000, 100_000}) {
            StadiumScene.Spec spec = new StadiumScene.Spec();
            spec.capacity = capacity; spec.season = season;
            StadiumScene today = new StadiumScene(spec);
            require(!today.hasProject() && today.getVertexCount() > 10_000, "Estádio pronto com projeto ou vazio");
            for (String spot : new String[]{StadiumScene.PITCH, StadiumScene.STANDS, StadiumScene.TICKETS}) require(today.hotspot(spot) != null, "Sem " + spot);
            if (capacity > 75_000) continue;
            StadiumScene.Spec plan = new StadiumScene.Spec();
            plan.capacity = capacity; plan.season = season; plan.projectCapacity = capacity + 25_000;
            require(new StadiumScene(plan).hasProject() && !plan.equals(spec), "Prévia sem lugares novos em " + capacity);
            plan.progress = .5f;
            require(new StadiumScene(plan).hasProject(), "Obra sem parte a construir");
        }

        int before = 0;
        for (int level = 1; level <= 5; level++) {
            CampusScene.Spec spec = new CampusScene.Spec();
            for (int i = 0; i < 3; i++) spec.levels[i] = level;
            CampusScene campus = new CampusScene(spec);
            int size = campus.structures;
            require(!campus.hasProject(), "Campus com projeto sem obra");
            for (int facility = 0; facility < 3; facility++) {
                spec.preview = facility;
                require(new CampusScene(spec).hasProject() == level < 5, "Prévia errada no nível " + level);
                spec.preview = -1;
                spec.progress[facility] = .4f;
                if (level < 5) require(new CampusScene(spec).hasProject(), "Obra sem projeto no nível " + level);
                spec.progress[facility] = -1f;
            }
            require(size > before, "Nível " + level + " não acrescentou nada");
            before = size;
        }
        architecture();
        // primeiro sem o arquivo de movimentos: as poses escritas à mão precisam bastar
        require(MotionClips.get() == null, "Movimentos sem acesso a arquivos");
        athletes();
        com.badlogic.gdx.Gdx.files = (com.badlogic.gdx.Files) java.lang.reflect.Proxy.newProxyInstance(com.badlogic.gdx.Files.class.getClassLoader(),
            new Class<?>[]{com.badlogic.gdx.Files.class}, (proxy, method, values) -> new com.badlogic.gdx.files.FileHandle(
                new java.io.File(values[0].toString()).exists() ? values[0].toString() : "assets/" + values[0]));
        require(MotionClips.get() != null, "Arquivo de movimentos ausente ou estragado");
        athletes();
        steps();
        dives();
        keepers();
        System.out.println("Scenes: seats follow capacity, tiers, previews, works, facility levels and athletes OK.");
    }

    /** Em qualquer pose e a qualquer velocidade, o atleta fica inteiro, no chão e com medidas de gente. */
    private static void athletes() {
        StadiumScene.Spec spec = new StadiumScene.Spec();
        StadiumScene normal = new StadiumScene(spec);
        spec.matchday = true;
        require(new StadiumScene(spec).hotspot(StadiumScene.PITCH) == null && normal.hotspot(StadiumScene.PITCH) != null, "Dia de jogo não pode ter pontos da maquete");
        PitchCast cast = new PitchCast();
        com.badlogic.gdx.graphics.Color white = com.badlogic.gdx.graphics.Color.WHITE;
        AthleteModel.Level[] levels = AthleteModel.levels();
        for (AthleteModel.Level level : levels) {
            require(level.vertices.length / AthleteModel.FLOATS <= 65535, "Vértices demais para índices de 16 bits");
            for (int i = 0; i < level.vertices.length; i++) require(!Float.isNaN(level.vertices[i]), "Vértice sem posição");
        }
        require(levels[0].vertices.length > levels[1].vertices.length * 2 && levels[1].vertices.length > levels[2].vertices.length * 2, "Níveis de detalhe sem diferença");
        AthleteModel.Level far = levels[2];
        AthleteRig rig = new AthleteRig();
        com.badlogic.gdx.math.Vector3 a = new com.badlogic.gdx.math.Vector3(), b = new com.badlogic.gdx.math.Vector3();
        PitchCast.Figure one = cast.figures[9];
        one.kit = new PitchCast.Kit(white, white, white, white, white, null);
        one.visible = true;
        one.number = 10;
        for (PitchCast.Mood mood : PitchCast.Mood.values()) for (float speed : new float[]{0f, 3f, 8f}) {
            cast.cut();
            one.mood = mood;
            for (int i = 0; i < 90; i++) { one.at(i * speed / 60f, 5f); cast.update(1f / 60f); }
            rig.pose(one);
            float[] low = {9f, 9f, 9f}, high = {-9f, -9f, -9f};
            for (int i = 0; i < far.vertices.length; i += AthleteModel.FLOATS) {
                float[] v = far.vertices;
                rig.place((int) v[i + 6], v[i], v[i + 1], v[i + 2], a);
                rig.place((int) v[i + 7], v[i], v[i + 1], v[i + 2], b);
                a.lerp(b, v[i + 8]).sub(one.x, 0f, one.z);
                low[0] = Math.min(low[0], a.x); low[1] = Math.min(low[1], a.y); low[2] = Math.min(low[2], a.z);
                high[0] = Math.max(high[0], a.x); high[1] = Math.max(high[1], a.y); high[2] = Math.max(high[2], a.z);
            }
            require(low[1] > PitchCast.GROUND - (mood == PitchCast.Mood.KNEEL ? .16f : .12f) && low[1] < PitchCast.GROUND + 1f, mood + " a " + speed + " m/s com o pé em " + low[1]);
            require(high[1] < 3.6f && high[0] - low[0] < 2.6f && high[2] - low[2] < 2.6f, mood + " fora de proporção");
        }
    }

    /** O pé apoiado não patina: enquanto o corpo avança, ele fica onde pisou. */
    private static void steps() {
        com.badlogic.gdx.math.Vector3 left = new com.badlogic.gdx.math.Vector3(), right = new com.badlogic.gdx.math.Vector3();
        for (float speed : new float[]{1.3f, 2.6f, 4.5f, 7.5f}) {
            PitchCast cast = new PitchCast();
            PitchCast.Figure one = cast.figures[4];
            com.badlogic.gdx.graphics.Color white = com.badlogic.gdx.graphics.Color.WHITE;
            one.kit = new PitchCast.Kit(white, white, white, white, white, null);
            one.visible = true;
            float slip = 0f, last = 0f;
            int planted = 0, steps = 0, side = 0;
            for (int i = 0; i < 360; i++) {
                one.at(i * speed / 60f, 5f);
                cast.update(1f / 60f);
                one.motion.body.ankle(1, left);
                one.motion.body.ankle(-1, right);
                require(!Float.isNaN(left.y + right.y + one.motion.body.hipY), "Pose sem número a " + speed + " m/s");
                int now = Math.min(left.y, right.y) > .125f ? 0 : left.y < right.y ? 1 : -1;
                com.badlogic.gdx.math.Vector3 foot = now > 0 ? left : right;
                float at = one.motion.x(one) + foot.z * com.badlogic.gdx.math.MathUtils.sinDeg(one.yaw) + foot.x * com.badlogic.gdx.math.MathUtils.cosDeg(one.yaw);
                if (i > 90 && now != 0 && now == side) { slip += Math.abs(at - last) * 60f; planted++; }
                if (i > 90 && now != 0 && now != side) steps++;
                side = now;
                last = at;
            }
            require(steps >= 4, "Quase não dá passos a " + speed + " m/s: " + steps);
            require(planted > 0 && slip / planted < speed * .35f, "O pé patina a " + speed + " m/s: " + slip / Math.max(1, planted));
        }
    }

    /** O goleiro voa para onde vai, mesmo que antes tenha dado um passo para o outro lado. */
    private static void dives() {
        com.badlogic.gdx.math.Vector3 head = new com.badlogic.gdx.math.Vector3();
        for (int way = -1; way <= 1; way += 2) {
            PitchCast cast = new PitchCast();
            PitchCast.Figure keeper = cast.figures[0];
            com.badlogic.gdx.graphics.Color white = com.badlogic.gdx.graphics.Color.WHITE;
            keeper.kit = new PitchCast.Kit(white, white, white, white, white, null);
            keeper.visible = true;
            keeper.mood = PitchCast.Mood.KEEPER;
            cast.ball.set(0f, .21f, 12f);
            float x = 0f;
            for (int i = 0; i < 90; i++) {
                x += i < 40 ? 0f : i < 60 ? -way * 1.4f / 60f : way * 3.6f / 60f;
                keeper.at(x, 0f);
                keeper.lift = i < 60 ? 0f : Math.min(.4f, .06f + (i - 60) * .02f);
                cast.update(1f / 60f);
            }
            keeper.motion.body.head(0f, 1.65f, 0f, head);
            float across = head.x * com.badlogic.gdx.math.MathUtils.cosDeg(keeper.yaw) + head.z * com.badlogic.gdx.math.MathUtils.sinDeg(keeper.yaw);
            require(across * way > .4f, "O goleiro caiu de costas para a bola: " + across);
        }
    }

    /** O goleiro nunca dá as costas ao campo, esteja a bola onde estiver e corra ele para onde for. */
    private static void keepers() {
        for (int end = -1; end <= 1; end += 2) for (int run = 0; run < 24; run++) {
            java.util.Random luck = new java.util.Random(run * 31L + end);
            PitchCast cast = new PitchCast();
            PitchCast.Figure keeper = cast.figures[0];
            com.badlogic.gdx.graphics.Color white = com.badlogic.gdx.graphics.Color.WHITE;
            keeper.kit = new PitchCast.Kit(white, white, white, white, white, null);
            keeper.visible = true;
            keeper.guards = end;
            float x = end * 46f, z = 0f, toX = x, toZ = 0f, ballX = 0f, ballZ = 0f, aimX = 0f, aimZ = 0f, pace = 1f;
            for (int i = 0; i < 900; i++) {
                if (i % 45 == 0) { // a bola pode estar em qualquer lugar, até dentro do gol
                    aimX = end * (luck.nextInt(4) == 0 ? 54f : luck.nextFloat() * 52f); aimZ = (luck.nextFloat() - .5f) * 50f;
                    toX = end * (34f + luck.nextFloat() * 18f); toZ = (luck.nextFloat() - .5f) * 22f; pace = 1f + luck.nextFloat() * 6f;
                    keeper.mood = luck.nextInt(3) == 0 ? PitchCast.Mood.PLAY : PitchCast.Mood.KEEPER;
                }
                ballX += (aimX - ballX) * .06f; ballZ += (aimZ - ballZ) * .06f;
                float dx = toX - x, dz = toZ - z, far = (float) Math.sqrt(dx * dx + dz * dz), step = Math.min(far, pace / 60f);
                if (far > .01f) { x += dx / far * step; z += dz / far * step; }
                cast.ball.set(ballX, .21f, ballZ);
                keeper.at(x, z);
                cast.update(1f / 60f);
                float field = end > 0 ? -90f : 90f, off = Math.abs(((keeper.yaw - field) % 360f + 540f) % 360f - 180f);
                require(off < 90f, "O goleiro deu as costas ao campo: " + off + " graus");
            }
        }
    }

    /** Cada tipo de estádio e cada estilo de centro existe em qualquer tamanho e época, e nenhum é igual ao outro. */
    private static void architecture() {
        java.util.Set<Integer> shapes = new java.util.HashSet<>();
        for (StadiumScene.Architecture type : StadiumScene.Architecture.values()) {
            for (int season : new int[]{1969, 2012}) for (int capacity : new int[]{5_000, 36_000, 100_000}) {
                StadiumScene.Spec spec = new StadiumScene.Spec();
                spec.type = type; spec.season = season; spec.capacity = capacity; spec.club = "Clube";
                StadiumScene scene = new StadiumScene(spec);
                require(scene.getVertexCount() > 10_000 && !scene.hasProject() && scene.hotspot(StadiumScene.STANDS) != null, type + " vazio com " + capacity);
                if (season == 2012 && capacity == 36_000) shapes.add(scene.getVertexCount());
                if (capacity > 75_000) continue;
                spec.projectCapacity = capacity + 20_000; spec.progress = .5f;
                require(new StadiumScene(spec).hasProject(), type + " não consegue crescer");
            }
            require(blocks(type.order).equals(blocks(StadiumScene.order(0))), type + " perdeu ou repetiu um bloco de arquibancada");
        }
        require(shapes.size() == StadiumScene.Architecture.values().length, "Tipos de estádio iguais entre si");
        shapes.clear();
        for (CampusScene.Look look : CampusScene.Look.values()) {
            int before = 0;
            for (int level = 1; level <= 5; level++) {
                CampusScene.Spec spec = new CampusScene.Spec();
                spec.look = look; spec.season = 2012;
                for (int i = 0; i < 3; i++) spec.levels[i] = level;
                int size = new CampusScene(spec).structures;
                require(size > before, look + ": nível " + level + " não acrescentou nada");
                before = size;
            }
            shapes.add(before);
        }
        require(shapes.size() == CampusScene.Look.values().length, "Estilos de centro iguais entre si");
        require(CampusScene.Look.of("Madrid", 1969) == CampusScene.Look.MODERNIST && CampusScene.Look.of("Madrid", 2005) == CampusScene.Look.WAVE, "Centro fora de época");
    }

    private static java.util.Set<String> blocks(int[][] order) {
        java.util.Set<String> all = new java.util.HashSet<>();
        for (int[] block : order) require(all.add(java.util.Arrays.toString(block)), "Bloco repetido");
        return all;
    }

    private static void require(boolean ok, String message) { if (!ok) throw new AssertionError(message); }
}
