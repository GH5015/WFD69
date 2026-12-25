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
        athletes();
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
        SceneMesh mesh = new SceneMesh();
        AthleteMesh athletes = new AthleteMesh(mesh);
        PitchCast.Figure one = cast.figures[9];
        one.kit = new PitchCast.Kit(white, white, white, white, white, null);
        one.visible = true;
        one.number = 10;
        for (PitchCast.Mood mood : PitchCast.Mood.values()) for (float speed : new float[]{0f, 3f, 8f}) {
            cast.cut();
            one.mood = mood;
            for (int i = 0; i < 90; i++) { one.at(i * speed / 60f, 5f); cast.update(1f / 60f); }
            mesh.clear();
            athletes.draw(one, one.x + 3f, one.z);
            float[] low = {9f, 9f, 9f}, high = {-9f, -9f, -9f};
            mesh.bounds(one.x, one.z, low, high);
            require(mesh.vertices() * 23 <= PitchView.MOVING_VERTICES - 12_000, "O elenco inteiro não cabe na malha: " + mesh.vertices());
            require(low[1] > PitchCast.GROUND - (mood == PitchCast.Mood.KNEEL ? .16f : .12f) && low[1] < PitchCast.GROUND + 1f, mood + " a " + speed + " m/s com o pé em " + low[1]);
            require(high[1] < 3.6f && high[0] - low[0] < 2.6f && high[2] - low[2] < 2.6f, mood + " fora de proporção");
        }
    }

    private static void require(boolean ok, String message) { if (!ok) throw new AssertionError(message); }
}
