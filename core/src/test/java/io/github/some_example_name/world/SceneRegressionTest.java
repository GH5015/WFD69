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
        System.out.println("Scenes: seats follow capacity, tiers, previews, works and every facility level OK.");
    }

    private static void require(boolean ok, String message) { if (!ok) throw new AssertionError(message); }
}
