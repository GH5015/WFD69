package io.github.some_example_name.utils;

import com.badlogic.gdx.Files;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import io.github.some_example_name.database.DraftClassRepository;
import io.github.some_example_name.database.GameDatabase;
import io.github.some_example_name.model.Club;
import io.github.some_example_name.model.Player;
import io.github.some_example_name.utils.PlayerAppearance.Trait;
import io.github.some_example_name.world.AthleteFace;
import io.github.some_example_name.world.PitchCast;

import java.io.File;
import java.lang.reflect.Proxy;
import java.util.HashSet;
import java.util.Set;

/** Ficha de aparência: tabela válida, todo jogador real coberto e resultado sempre igual. */
public final class PlayerAppearanceTest {
    public static void main(String[] args) {
        Gdx.files = (Files) Proxy.newProxyInstance(Files.class.getClassLoader(), new Class<?>[]{Files.class},
            (proxy, method, values) -> new FileHandle(new File(values[0].toString()).exists() ? values[0].toString() : "assets/" + values[0]));
        table();
        everyone();
        codes();
        invented();
        faces();
        System.out.println("Appearance: table, draft classes, codes and invented players OK.");
    }

    private static void table() {
        String[] lines = Gdx.files.internal(PlayerAppearance.TABLE).readString("UTF-8").split("\\r?\\n");
        require(lines.length > 3000, "Tabela incompleta: " + lines.length);
        Set<String> seen = new HashSet<>();
        for (String line : lines) {
            if (line.startsWith("#")) continue;
            String[] parts = line.split("\\|");
            require(parts.length == 3 && parts[2].length() == 6, "Linha inválida: " + line);
            require(seen.add(parts[0] + "|" + parts[1]), "Jogador repetido: " + line);
            for (int i = 0; i < 6; i++) {
                int value = Character.digit(parts[2].charAt(i), 36);
                require(value >= 0 && value < Trait.values()[i].count(), "Valor fora da lista: " + line);
                require(PlayerAppearance.original(parts[0], parts[1]).get(Trait.values()[i]) == value, "A tabela não chegou à ficha: " + line);
            }
        }
    }

    private static void everyone() {
        for (int year = 1970; year <= 2026; year++) for (Player player : DraftClassRepository.getClassForYear(year))
            require(PlayerAppearance.isKnown(player.getName(), player.getNationality()), "Sem aparência: " + player.getName() + " (" + player.getNationality() + ", " + year + ")");
        for (Club club : new GameDatabase().getClubs()) for (Player player : club.getSquad()) {
            PitchCast.Figure figure = new PitchCast.Figure();
            PlayerAppearance.apply(figure, player, 0);
            require(figure.hairStyle >= 0 && figure.hairStyle < Trait.CUT.count() && figure.height > .8f && figure.height < 1.25f, "Ficha inválida para " + player.getName());
            for (float value : figure.face) require(value >= -1.2f && value <= 1.2f, "Rosto deformado em " + player.getName());
        }
    }

    private static void codes() {
        PlayerAppearance look = PlayerAppearance.original("Pelé", "Brasil");
        require(look.equals(PlayerAppearance.original("Pelé", "Brasil")), "O mesmo nome deu duas fichas");
        for (Trait trait : Trait.values()) {
            PlayerAppearance changed = look.with(trait, look.get(trait) + 1);
            require(!changed.equals(look) && changed.with(trait, look.get(trait)).equals(look), "Traço sem efeito: " + trait);
            require(look.with(changed.code()).equals(changed), "O código não guardou " + trait);
            require(look.with(trait, -1).get(trait) == trait.count() - 1, "A lista não dá a volta em " + trait);
        }
        require(look.with("zz?").equals(look) && look.with("").equals(look), "Código estragado mudou a ficha");
    }

    private static void invented() {
        Set<String> kinds = new HashSet<>();
        for (int i = 0; i < 400; i++) {
            PlayerAppearance look = PlayerAppearance.original("Fulano " + i, "Brasil");
            require(look.equals(PlayerAppearance.original("Fulano " + i, "Brasil")), "Sorteio mudou sozinho");
            kinds.add(look.code().substring(0, 6));
        }
        require(kinds.size() > 150, "Pouca variedade: " + kinds.size());
    }

    /** Cada modelo do editor existe no rosto 3D, muda alguma coisa e não dobra a pele. */
    private static void faces() {
        Trait[] traits = Trait.values();
        int first = Trait.EYE_MODEL.ordinal();
        require(traits.length - first == AthleteFace.groups(), "Editor e rosto 3D com grupos diferentes");
        PlayerAppearance look = PlayerAppearance.original("Fulano", "Itália");
        for (int g = 0; g < AthleteFace.groups(); g++) {
            Trait trait = traits[first + g];
            require(trait.count() == AthleteFace.models(g), "Modelos sem nome ou sem forma em " + trait);
            Set<String> shapes = new HashSet<>();
            for (int i = 0; i < trait.count(); i++) {
                PitchCast.Figure figure = new PitchCast.Figure();
                look.with(trait, i).apply(figure, 25);
                for (float value : figure.morph) require(Math.abs(value) <= .60f, "Rosto deformado: " + trait.option(i));
                shapes.add(java.util.Arrays.toString(figure.morph) + java.util.Arrays.toString(figure.brow));
            }
            require(shapes.size() == trait.count(), "Modelos repetidos em " + trait);
        }
        // ajuste salvo antes dos modelos existirem continua valendo
        PlayerAppearance old = look.with("3102011234012");
        require(old.code().startsWith("3102011234012") && old.code().substring(13).equals(look.code().substring(13)), "Código antigo não vale mais");
        PlayerAppearance other = look.shuffled(7);
        require(!other.equals(look) && other.code().substring(0, 6).equals(look.code().substring(0, 6)), "O sorteio mexeu em pele ou cabelo");
    }

    private static void require(boolean ok, String message) { if (!ok) throw new AssertionError(message); }
}
