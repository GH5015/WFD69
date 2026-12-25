package io.github.some_example_name.screens;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Dialog;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.utils.Align;
import io.github.some_example_name.Main;
import io.github.some_example_name.database.HistoricalStaff;
import io.github.some_example_name.model.Club;
import io.github.some_example_name.model.Money;
import io.github.some_example_name.model.PlayerNegotiation;
import io.github.some_example_name.model.StaffMember;
import io.github.some_example_name.model.StaffNegotiationService;
import io.github.some_example_name.utils.GameDialog;
import io.github.some_example_name.utils.ScreenUI;
import io.github.some_example_name.utils.StyleFactory;

import java.util.ArrayList;
import java.util.List;

/** Mesa de negociação da comissão técnica: compara quem está no cargo com quem chega. */
final class StaffContractDialog {
    private StaffContractDialog() { }

    static void show(final Main game, final Club club, final StaffMember candidate, final Texture star, final Stage stage, final Runnable onSigned) {
        final int season = game.league.getCurrentSeason();
        final StaffMember current = club.getStaffMember(candidate.getRole());
        final boolean renewal = current != null && current.getName().equals(candidate.getName());

        NegotiationDesk.Case deal = new NegotiationDesk.Case() {
            @Override long asking(int duration) { return StaffNegotiationService.askingSalary(game.league, club, candidate, duration); }
            @Override int chance(long offered, int duration) { return StaffNegotiationService.acceptanceChance(game.league, club, candidate, offered, duration); }
            @Override String reading(long offered, int duration) {
                if (offered < StaffNegotiationService.requestedSalary(candidate, season, duration) * PlayerNegotiation.INSULT_RATIO)
                    return "Muito abaixo do que a função paga: a conversa não anda assim.";
                return NegotiationDesk.reading(offered, asking(duration), chance(offered, duration),
                    PlayerNegotiation.MAX_ROUNDS - StaffNegotiationService.session(game.league, club, candidate).rounds);
            }
            @Override String yearNote(long offered, int duration) { return "pede " + Money.format(asking(duration)); }
            @Override List<Object[]> shortcuts(int duration) {
                List<Object[]> list = new ArrayList<>();
                if (current != null) list.add(new Object[] {renewal ? "SALÁRIO ATUAL" : "CARGO HOJE", current.getAnnualSalary()});
                list.add(new Object[] {"BARGANHA", NegotiationDesk.bargain(asking(duration))});
                list.add(new Object[] {"PEDIDA", asking(duration)});
                return list;
            }
            @Override void impact(Table panel, long offered, int duration) {
                panel.add(ScreenUI.createSectionTitle(game.skin, renewal ? "RENOVAÇÃO DO CARGO" : "TROCA NO CARGO")).left().padBottom(10f).row();
                if (current != null && !renewal) {
                    member(panel, "SAI", current, StyleFactory.BORDER_SOFT);
                    member(panel, "CHEGA", candidate, StyleFactory.GOLD);
                } else member(panel, renewal ? "CONTINUA" : "CHEGA", candidate, StyleFactory.GOLD);
                long before = club.getFinance().getAnnualStaffPayroll();
                long after = before - (current == null ? 0L : current.getAnnualSalary()) + offered;
                NegotiationDesk.fact(game, panel, "Comissão hoje, por ano", Money.format(before), StyleFactory.TEXT_PRIMARY);
                NegotiationDesk.fact(game, panel, "Comissão com o acordo", Money.format(after), after > before ? ScreenUI.WARNING : ScreenUI.SUCCESS);
                NegotiationDesk.fact(game, panel, "Diferença por mês", Money.signed((after - before) / 12L), after > before ? ScreenUI.WARNING : ScreenUI.SUCCESS);
                NegotiationDesk.fact(game, panel, "Custo total do contrato", Money.format(offered * duration), StyleFactory.SOFT_YELLOW);
                NegotiationDesk.fact(game, panel, "Vínculo até", String.valueOf(season + duration), StyleFactory.TEXT_PRIMARY);
                panel.add().expandY().row();
                Label note = ScreenUI.createSubtitle(game.skin, "Salário pago pelo caixa do clube, fora do Salary Cap dos jogadores.");
                note.setWrap(true);
                panel.add(note).growX().minWidth(0f);
            }
            private void member(Table panel, String tag, StaffMember member, Color border) {
                Table card = new Table();
                card.background(StyleFactory.createRoundedPanel(StyleFactory.SURFACE_RAISED, border));
                card.pad(8f, 12f, 8f, 12f);
                Table copy = new Table();
                copy.left();
                Label name = ScreenUI.createBoldValue(game.skin, member.getName(), StyleFactory.TEXT_PRIMARY, Align.left);
                name.setEllipsis(true);
                copy.add(ScreenUI.createSubtitle(game.skin, tag)).left().row();
                copy.add(name).growX().minWidth(0f).left().row();
                copy.add(ScreenUI.createSubtitle(game.skin, member.getSpecialty())).left();
                card.add(copy).growX().minWidth(0f);
                card.add(ScreenUI.createStarRating(star, member.getDisplayRating(), 19f)).right();
                panel.add(card).growX().height(94f).padBottom(8f).row();
            }
            @Override NegotiationDesk.Reply send(long offered, int duration) {
                StaffNegotiationService.Result result = StaffNegotiationService.submit(game.league, club, candidate, offered, duration);
                return new NegotiationDesk.Reply(result.accepted, result.message,
                    result.counterSalary, duration);
            }
            @Override void signed(long offered, int duration) {
                game.requestAutosave();
                onSigned.run();
                Dialog confirmation = new GameDialog("CONTRATO ASSINADO", game.skin);
                confirmation.text(candidate.getName() + " • " + candidate.getRole().getLabel() + "\n" + Money.exact(offered) + " por ano, "
                    + NegotiationDesk.span(duration) + ".\nO salário já entra nas despesas da comissão técnica.");
                confirmation.button("CONTINUAR");
                confirmation.show(stage);
            }
        };
        deal.eyebrow = renewal ? "RENOVAÇÃO DA COMISSÃO TÉCNICA" : "CONTRATAÇÃO PARA A COMISSÃO TÉCNICA";
        deal.name = candidate.getName();
        deal.subtitle = candidate.getRole().getLabel() + "  •  " + candidate.getNationality();
        deal.badge = candidate.getRole().getLabel().toUpperCase();
        deal.portrait = portrait(game, candidate);
        deal.facts.add(new String[] {"Especialidade", candidate.getSpecialty()});
        HistoricalStaff.Figure figure = HistoricalStaff.find(candidate.getName());
        if (figure != null) deal.interestNote = figure.story;
        deal.facts.add(new String[] {"Pedida inicial", Money.format(candidate.getAnnualSalary())});
        deal.facts.add(new String[] {"Vontade de vir", new String[] {"Pequena", "Baixa", "Média", "Alta", "Enorme"}[StaffNegotiationService.interest(club, candidate) - 1]});
        deal.interest = ScreenUI.createStarRating(star, candidate.getDisplayRating(), 26f);
        deal.interestTitle = "NÍVEL";
        deal.preferredYears = deal.years = StaffNegotiationService.preferredYears(candidate, season);
        deal.step = Math.max(1_000L, Math.round(candidate.getAnnualSalary() / 100_000d) * 1_000L);
        deal.floor = Math.max(10_000L, candidate.getAnnualSalary() / 20_000L * 10_000L);
        deal.ceiling = candidate.getAnnualSalary() * 16L / 10L / 10_000L * 10_000L + 10_000L;
        deal.salary = deal.asking(deal.years);
        deal.opening = "Estou ouvindo. Prefiro " + NegotiationDesk.span(deal.years) + " por " + Money.exact(deal.salary) + " ao ano.";
        NegotiationDesk.open(game, stage, "staff-contract-dialog", deal);
    }

    /** Sem foto de comissão no jogo: as iniciais em uma placa do cargo. */
    private static Table portrait(Main game, StaffMember member) {
        StringBuilder initials = new StringBuilder();
        for (String part : member.getName().trim().split("\\s+")) if (initials.length() < 2 && Character.isLetter(part.charAt(0))) initials.append(part.charAt(0));
        Table plate = new Table();
        plate.background(StyleFactory.createRoundedPanel(StyleFactory.SELECTED, StyleFactory.GOLD));
        Label letters = new Label(initials.toString().toUpperCase(), game.skin, "font-title");
        letters.setFontScale(1.7f);
        letters.setColor(StyleFactory.SOFT_YELLOW);
        plate.add(letters);
        return plate;
    }
}
