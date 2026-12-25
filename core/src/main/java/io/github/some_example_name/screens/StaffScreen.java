package io.github.some_example_name.screens;

import io.github.some_example_name.model.Money;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Dialog;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Stack;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ClickListener;
import com.badlogic.gdx.utils.Align;
import io.github.some_example_name.utils.GameDialog;
import io.github.some_example_name.Main;
import io.github.some_example_name.model.Club;
import io.github.some_example_name.model.ClubFacilities;
import io.github.some_example_name.model.ClubFacility;
import io.github.some_example_name.model.DraftScoutManager;
import io.github.some_example_name.model.StaffMember;
import io.github.some_example_name.model.StaffRole;
import io.github.some_example_name.database.StaffDatabase;
import io.github.some_example_name.database.HistoricalStaff;
import io.github.some_example_name.utils.ClubColors;
import io.github.some_example_name.utils.ClubLogoAssets;
import io.github.some_example_name.world.CampusScene;
import io.github.some_example_name.world.SceneView;
import io.github.some_example_name.utils.ResponsiveViewport;
import io.github.some_example_name.utils.ScreenUI;
import io.github.some_example_name.utils.StyleFactory;
import io.github.some_example_name.utils.TableSort;

import java.util.List;

/** Gestão de comissão por cargo, com profissionais disponíveis na Off Season. */
public class StaffScreen implements Screen {
    private static final java.util.Locale PT_BR = new java.util.Locale("pt", "BR");
    private final Main game; private final Club club; private final Stage stage; private final Texture starTexture; private StaffRole selectedRole=StaffRole.COACH;
    private final Texture crest;
    private final SceneView view;
    /** Mostra o mercado no lugar da maquete; {@code preview} acende o próximo nível da estrutura. */
    private boolean market, preview;
    public StaffScreen(Main game,Club club){this.game=game;this.club=club;stage=new Stage(new ResponsiveViewport());starTexture=ScreenUI.loadTintableIcon("Icons8/icons8-estrela-48.png");
        crest = club.getLogoPath() != null && Gdx.files.internal(club.getLogoPath()).exists() ? ClubLogoAssets.load(club.getLogoPath()) : null;
        view = new SceneView(game.skin);
        view.setName("campus-view");
        view.setPicker(this::pickedPlace);
        view.select(place(selectedRole), false);
    }
    @Override public void show(){Gdx.input.setInputProcessor(stage);refresh();}
    private final TableSort<StaffMember> sort = new TableSort<StaffMember>()
        .column("PROFISSIONAL", java.util.Comparator.comparing(StaffMember::getName))
        .column("NÍVEL", java.util.Comparator.comparingDouble(StaffMember::getDisplayRating))
        .column("ESPECIALIDADE", java.util.Comparator.comparing((StaffMember member) -> String.valueOf(member.getSpecialty())))
        .column("SALÁRIO/ANO", java.util.Comparator.comparingLong(StaffMember::getAnnualSalary))
        .column("CONTRATO", java.util.Comparator.comparingInt(StaffMember::getContractEndYear));

    private void refresh(){io.github.some_example_name.utils.ScrollPositionMemory.capture(stage,getClass().getName());stage.clear();Stack root=new Stack();root.setFillParent(true);stage.addActor(root);root.add(new Image(game.background));boolean offseason="OFFSEASON".equals(game.league.getCurrentStage());Table page=ScreenUI.createPage(true);page.add(ScreenUI.createHeader(game.skin,"COMISSÃO E ESTRUTURAS",club.getName().toUpperCase()+" • "+(offseason?"OFF SEASON":"CONTRATAÇÕES NA OFF SEASON • OBRAS O ANO TODO"))).growX().height(ScreenUI.HEADER_HEIGHT).padBottom(10).row();Table summary=ScreenUI.createPanel();summary.add(ScreenUI.createStatusBox(game.skin,"COMISSÃO / ANO",money(annualCost()),StyleFactory.SOFT_YELLOW)).growX().uniformX().padRight(8);summary.add(ScreenUI.createStatusBox(game.skin,"ESTRUTURAS / ANO",money(facilitiesCost()),StyleFactory.SOFT_YELLOW)).growX().uniformX().padRight(8);summary.add(ScreenUI.createStatusBox(game.skin,"CAIXA",money(club.getFinance().getBalance()),ScreenUI.SUCCESS)).growX().uniformX();page.add(summary).growX().height(80).padBottom(9).row();page.add(tabs()).growX().height(96).padBottom(9).row();page.add(modes()).growX().height(42).padBottom(9).row();
        updateView();
        if (market) {
            Table role = new Table();
            role.add(currentPanel(offseason)).grow().uniformX().padRight(9);
            role.add(facilityPanel()).grow().uniformX();
            page.add(role).growX().height(300).padBottom(9).row();
            page.add(candidatesPanel(offseason)).grow().minHeight(150).row();
        } else {
            Table campus = new Table(), side = new Table();
            campus.add(view).grow().minWidth(0f).padRight(12f);
            side.add(currentPanel(offseason)).growX().minWidth(0f).height(290f).padBottom(9f).row();
            side.add(facilityPanel()).grow().minWidth(0f);
            campus.add(side).width(500f).growY();
            page.add(campus).grow().row();
        }
        root.add(page);NavigationDrawer.attach(stage,game,club,"STAFF");io.github.some_example_name.utils.ScrollPositionMemory.restore(stage,getClass().getName());}
    private Table modes() {
        Table row = new Table();
        row.left();
        final int available = candidates(selectedRole).size();
        row.add(mode("staff-mode-campus", "CENTRO DE TREINAMENTO", false)).height(40f).minWidth(280f).padRight(8f);
        row.add(mode("staff-mode-market", "MERCADO DE PROFISSIONAIS • " + available, true)).height(40f).minWidth(320f);
        TextButton stadium = ScreenUI.createSecondaryButton(game.skin, "ESTÁDIO →");
        stadium.setName("staff-stadium");
        stadium.addListener(new ClickListener() {
            @Override public void clicked(InputEvent e, float x, float y) { game.setScreen(ClubProfileScreen.stadium(game, club)); }
        });
        row.add(stadium).height(40f).minWidth(180f).expandX().right();
        return row;
    }

    private TextButton mode(String name, String text, final boolean target) {
        TextButton button = ScreenUI.createInteractiveButton(text, game.skin);
        button.setName(name);
        ScreenUI.setSelected(button, market == target);
        button.addListener(new ClickListener() {
            @Override public void clicked(InputEvent e, float x, float y) { market = target; refresh(); }
        });
        return button;
    }

    /** Lugar do centro de treinamento em que cada profissional trabalha. */
    private static String place(StaffRole role) {
        ClubFacility facility = ClubFacility.forRole(role);
        return facility == null ? CampusScene.FIELD : facility.name();
    }

    private void pickedPlace(String place) {
        StaffRole next = CampusScene.FIELD.equals(place) ? StaffRole.COACH : CampusScene.MEDICAL.equals(place) ? StaffRole.DOCTOR
            : CampusScene.SCOUTING.equals(place) ? StaffRole.SCOUT
            // dois profissionais dividem o mesmo prédio: um novo clique passa para o outro
            : selectedRole == StaffRole.FITNESS_COACH ? StaffRole.DEVELOPMENT_DIRECTOR : StaffRole.FITNESS_COACH;
        choose(next, false);
    }

    private void choose(StaffRole role, boolean travel) {
        if (role != selectedRole) preview = false;
        selectedRole = role;
        view.select(place(role), travel);
        refresh();
    }

    private void updateView() {
        ClubColors colors = ClubColors.of(club);
        ClubFacilities facilities = club.getFacilities();
        final CampusScene.Spec spec = new CampusScene.Spec();
        spec.shirt = colors.shirt;
        spec.trim = colors.trim;
        spec.seed = Math.abs(club.getName().hashCode() % 97);
        spec.club = club.getName();
        spec.season = game.league.getCurrentSeason();
        for (ClubFacility facility : ClubFacility.values()) {
            int level = facilities.getLevel(facility);
            spec.levels[facility.ordinal()] = level;
            if (facilities.isUpgrading(facility))
                spec.progress[facility.ordinal()] = 1f - facilities.getDaysRemaining(facility) / (float) Math.max(1, ClubFacility.getUpgradeDays(level));
        }
        ClubFacility shown = ClubFacility.forRole(selectedRole);
        if (preview && shown != null && facilities.canUpgrade(shown)) spec.preview = shown.ordinal();
        view.setClub(colors.shirt, colors.trim, crest, 0f);
        view.show(spec, () -> new CampusScene(spec));
        view.select(place(selectedRole), false);
    }

    /** Um cartão por cargo: quem ocupa, o nível e até quando vai o contrato. */
    private Table tabs() {
        Table row = new Table();
        for (final StaffRole role : StaffRole.values()) {
            StaffMember member = club.getStaffMember(role);
            boolean active = role == selectedRole, expired = member.getContractEndYear() <= game.league.getCurrentSeason();
            Table card = new Table();
            card.setName("staff-role-" + role.name());
            card.background(StyleFactory.createRoundedPanel(active ? StyleFactory.SELECTED : StyleFactory.SURFACE,
                active ? StyleFactory.GOLD : expired ? ScreenUI.WARNING : StyleFactory.BORDER_SOFT));
            card.pad(8f, 12f, 8f, 12f);
            Label title = ScreenUI.createBoldValue(game.skin, role.getLabel().toUpperCase(), active ? StyleFactory.SOFT_YELLOW : StyleFactory.TEXT_MUTED, Align.left);
            title.setFontScale(ScreenUI.TEXT_CAPTION);
            title.setEllipsis(true);
            card.add(title).colspan(2).growX().minWidth(0f).left().row();
            Label name = ScreenUI.createBoldValue(game.skin, member.getName(), StyleFactory.TEXT_PRIMARY, Align.left);
            name.setEllipsis(true);
            card.add(name).colspan(2).growX().minWidth(0f).left().padTop(3f).row();
            card.add(ScreenUI.createStarRating(starTexture, member.getDisplayRating(), 15f)).left().padTop(5f);
            Label contract = ScreenUI.createBoldValue(game.skin, expired ? "EXPIRADO" : "até " + member.getContractEndYear(), expired ? ScreenUI.WARNING : StyleFactory.TEXT_SECONDARY, Align.right);
            contract.setFontScale(ScreenUI.TEXT_CAPTION);
            card.add(contract).right().expandX().padTop(5f);
            card.setTouchable(com.badlogic.gdx.scenes.scene2d.Touchable.enabled);
            card.addListener(new ClickListener() {
                @Override public void clicked(InputEvent e, float x, float y) { choose(role, true); }
            });
            row.add(card).growX().uniformX().minWidth(0f).growY().space(8f);
        }
        return row;
    }
    private Table currentPanel(boolean offseason){StaffMember member=club.getStaffMember(selectedRole);final StaffMember renewal=club.staffRenewalTerms(selectedRole,game.league.getCurrentSeason());final HistoricalStaff.Figure figure=HistoricalStaff.find(member.getName());boolean expired=member.getContractEndYear()<=game.league.getCurrentSeason();Table panel=ScreenUI.createPanel();panel.add(ScreenUI.createSectionTitle(game.skin,selectedRole.getLabel().toUpperCase())).left().expandX();panel.add(stars(member.getDisplayRating())).right().row();panel.add(ScreenUI.createBoldValue(game.skin,member.getName()+"  •  "+member.getNationality(),StyleFactory.CREME_AGED,Align.left)).colspan(2).left().padTop(8).row();if(figure!=null)panel.add(story(figure)).colspan(2).growX().minWidth(0f).padTop(4f).row();panel.add(ScreenUI.createSubtitle(game.skin,"Salário")).left().padTop(8);panel.add(ScreenUI.createBoldValue(game.skin,money(member.getAnnualSalary()),StyleFactory.CREME_AGED,Align.right)).right().padTop(8).row();panel.add(ScreenUI.createSubtitle(game.skin,"Contrato")).left().padTop(4);panel.add(ScreenUI.createBoldValue(game.skin,expired?"EXPIRADO":"até "+member.getContractEndYear(),expired?ScreenUI.WARNING:ScreenUI.SUCCESS,Align.right)).right().padTop(4).row();panel.add(ScreenUI.createSubtitle(game.skin,"ESPECIALIDADE")).left().padTop(5);panel.add(ScreenUI.createBoldValue(game.skin,member.getSpecialty(),StyleFactory.CREME_AGED,Align.right)).right().padTop(5).row();panel.add(ScreenUI.createSubtitle(game.skin,"IMPACTO NO SISTEMA")).left().padTop(5);panel.add(ScreenUI.createBoldValue(game.skin,systemImpact(selectedRole,member.getEffectLevel()),ScreenUI.SUCCESS,Align.right)).right().padTop(5).row();Table actions=new Table();TextButton renew=ScreenUI.createPrimaryButton(game.skin,renewal==null?"SE APOSENTA":"RENOVAR");renew.setName("staff-renew");renew.setDisabled(!offseason||renewal==null);renew.addListener(new ClickListener(){@Override public void clicked(InputEvent e,float x,float y){if(offseason&&renewal!=null)offer(renewal);}});actions.add(renew).width(145).height(38).padRight(6);TextButton replace=ScreenUI.createInteractiveButton("SUBSTITUIR",game.skin);replace.setDisabled(!offseason);replace.addListener(new ClickListener(){@Override public void clicked(InputEvent e,float x,float y){if(offseason){market=true;refresh();}}});replace.setName("staff-replace");if(!market)actions.add(replace).width(145).height(38);panel.add(actions).colspan(2).center().padTop(7);return panel;}
    /** O feito que tornou o profissional conhecido no futebol real. */
    private Label story(HistoricalStaff.Figure figure) {
        Label story = ScreenUI.createSubtitle(game.skin, "★ " + figure.story);
        story.setColor(StyleFactory.SOFT_YELLOW);
        story.setFontScale(ScreenUI.TEXT_CAPTION);
        story.setWrap(true);
        return story;
    }

    /** Estrutura em que o profissional selecionado trabalha e o efeito dos dois juntos. */
    private Table facilityPanel() {
        final ClubFacility facility = ClubFacility.forRole(selectedRole);
        Table panel = ScreenUI.createPanel();
        if (facility == null) {
            panel.add(ScreenUI.createSectionTitle(game.skin, "CAMPO PRINCIPAL")).left().expandX().row();
            Label text = ScreenUI.createSubtitle(game.skin, "O treinador depende só da própria qualidade. As estruturas ampliam ou limitam o trabalho "
                + "do scout, do médico, do preparador físico e do diretor de desenvolvimento.");
            text.setWrap(true);
            panel.add(text).growX().minWidth(0f).padTop(10f).row();
            panel.add().expandY();
            return panel;
        }
        final ClubFacilities facilities = club.getFacilities();
        final int level = facilities.getLevel(facility);
        boolean building = facilities.isUpgrading(facility), top = level >= ClubFacility.MAX_LEVEL;
        panel.add(ScreenUI.createSectionTitle(game.skin, facility.getLabel().toUpperCase())).left().expandX();
        panel.add(ScreenUI.createBoldValue(game.skin, "NÍVEL " + level + " DE " + ClubFacility.MAX_LEVEL, StyleFactory.SOFT_YELLOW, Align.right)).right().row();
        panel.add(ScreenUI.createBlockProgress(game.skin, level * 20, ClubFacility.MAX_LEVEL, StyleFactory.GOLD)).colspan(2).growX().height(12f).padTop(8f).row();
        facilityRow(panel, "Manutenção", money(facility.getAnnualCost(level)) + " / ano", StyleFactory.CREME_AGED);
        facilityRow(panel, building ? "Obra em andamento" : "Próximo nível",
            building ? "entrega em " + facilities.getDaysRemaining(facility) + (facilities.getDaysRemaining(facility) == 1 ? " dia" : " dias")
                : top ? "nível máximo"
                : money(ClubFacility.getUpgradeCost(level)) + " • " + ClubFacility.getUpgradeDays(level) + " dias",
            building ? ScreenUI.WARNING : StyleFactory.CREME_AGED);
        panel.add(ScreenUI.createSubtitle(game.skin, "Efeito do profissional com a estrutura")).colspan(2).left().padTop(8f).row();
        panel.add(ScreenUI.createBoldValue(game.skin, combinedImpact(), ScreenUI.SUCCESS, Align.left)).colspan(2).left().padTop(3f).row();
        if (!market) {
            Label next = ScreenUI.createSubtitle(game.skin, (top ? "Estrutura completa: " : building ? "Em construção: " : "O próximo nível traz: ") + nextPart(facility, level));
            next.setWrap(true);
            panel.add(next).colspan(2).growX().minWidth(0f).padTop(8f).row();
        }
        panel.add().expandY().row();
        Table actions = new Table();
        final TextButton upgrade = ScreenUI.createPrimaryButton(game.skin, "AMPLIAR");
        upgrade.setName("facility-upgrade");
        upgrade.setDisabled(!club.isUserControlled() || !facilities.canUpgrade(facility)
            || club.getFinance().getBalance() < ClubFacility.getUpgradeCost(level));
        upgrade.addListener(new ClickListener() {
            @Override public void clicked(InputEvent e, float x, float y) { if (!upgrade.isDisabled()) confirmFacility(facility, true); }
        });
        final TextButton reduce = ScreenUI.createInteractiveButton("REDUZIR", game.skin);
        reduce.setName("facility-reduce");
        reduce.setDisabled(!club.isUserControlled() || !facilities.canReduce(facility));
        reduce.addListener(new ClickListener() {
            @Override public void clicked(InputEvent e, float x, float y) { if (!reduce.isDisabled()) confirmFacility(facility, false); }
        });
        if (!market && facilities.canUpgrade(facility)) {
            TextButton look = ScreenUI.createInteractiveButton("VER PROJETO", game.skin);
            look.setName("facility-preview");
            ScreenUI.setSelected(look, preview);
            look.addListener(new ClickListener() {
                @Override public void clicked(InputEvent e, float x, float y) { preview = !preview; view.select(facility.name(), preview); refresh(); }
            });
            actions.add(look).width(138).height(38).padRight(6);
        }
        actions.add(upgrade).width(138).height(38).padRight(6);
        actions.add(reduce).width(138).height(38);
        panel.add(actions).colspan(2).center().padTop(7);
        return panel;
    }

    /** O que cada nível acrescenta à maquete. */
    private static String nextPart(ClubFacility facility, int level) {
        String[][] parts = {
            {"segundo campo e refletores", "ginásio envidraçado", "terceiro campo e andar de performance", "campo coberto"},
            {"ala de fisioterapia", "segundo andar da clínica", "piscina de hidroterapia", "torre com heliponto"},
            {"segundo andar", "sala de transmissões com antena", "torre de análise", "observatório da rede mundial"}};
        return level >= ClubFacility.MAX_LEVEL ? "todos os espaços já foram entregues." : parts[facility.ordinal()][level - 1] + ".";
    }

    private void facilityRow(Table panel, String name, String value, Color color) {
        panel.add(ScreenUI.createSubtitle(game.skin, name)).left().padTop(8f);
        panel.add(ScreenUI.createBoldValue(game.skin, value, color, Align.right)).right().padTop(8f).row();
    }

    private void confirmFacility(final ClubFacility facility, final boolean upgrade) {
        int level = club.getFacilityLevel(facility), target = upgrade ? level + 1 : level - 1;
        long difference = Math.abs(facility.getAnnualCost(target) - facility.getAnnualCost(level));
        Dialog dialog = new GameDialog(upgrade ? "AMPLIAR ESTRUTURA" : "REDUZIR ESTRUTURA", game.skin) {
            @Override protected void result(Object choice) {
                if (!Boolean.TRUE.equals(choice)) return;
                boolean done = upgrade ? club.startFacilityUpgrade(facility) : club.reduceFacility(facility);
                if (!done) return;
                if (game.draftScoutManager != null) game.draftScoutManager.syncWith(club);
                game.requestAutosave();
                refresh();
            }
        };
        dialog.text(facility.getLabel().toUpperCase() + "\nNível: " + level + " → " + target + (upgrade
            ? "\nCusto da obra: " + money(ClubFacility.getUpgradeCost(level)) + "\nEntrega: em " + ClubFacility.getUpgradeDays(level) + " dias"
                + "\nManutenção depois da entrega: + " + money(difference) + " por ano"
            : "\nEconomia: " + money(difference) + " por ano, a partir de agora"
                + "\nO dinheiro da obra não volta: para recuperar o nível será preciso construir de novo."));
        dialog.button("CANCELAR", false);
        dialog.button(upgrade ? "INICIAR OBRA" : "REDUZIR", true);
        dialog.show(stage);
    }

    private String combinedImpact() {
        switch (selectedRole) {
            case SCOUT:
                DraftScoutManager preview = new DraftScoutManager(3);
                preview.syncWith(club);
                return String.format(PT_BR, "%.1f%% por dia • %d observações", preview.getDailyProgressRate(), preview.getMaxScoutedPlayers());
            case DEVELOPMENT_DIRECTOR: return "Evolução do elenco: " + percent(club.getDevelopmentMultiplier());
            case FITNESS_COACH: return "Recuperação física: " + percent(club.getFitnessRecoveryMultiplier());
            default:
                int days = club.getMedicalRecoveryBonus();
                return "Lesões: " + percent(club.getInjuryRiskMultiplier())
                    + (days == 0 ? "" : " • volta " + days + (days == 1 ? " dia" : " dias") + " antes por semana");
        }
    }

    private static String percent(double multiplier) { return String.format(PT_BR, "%+.0f%%", (multiplier - 1d) * 100d); }

    private long facilitiesCost() {
        long total = 0L;
        for (ClubFacility facility : ClubFacility.values()) total += facility.getAnnualCost(club.getFacilityLevel(facility));
        return total;
    }

    private Table candidatesPanel(boolean offseason) {
        List<StaffMember> available = new java.util.ArrayList<>(candidates(selectedRole));
        sort.sort(available);
        Table panel = ScreenUI.createPanel();
        panel.top();
        Table title = new Table();
        title.add(ScreenUI.createSectionTitle(game.skin, "MERCADO • " + selectedRole.getLabel().toUpperCase())).left().expandX();
        title.add(ScreenUI.createSubtitle(game.skin, available.size() + (available.size() == 1 ? " DISPONÍVEL" : " DISPONÍVEIS")
            + (offseason ? "" : " • CONTRATAÇÃO NA OFF SEASON"))).right();
        panel.add(title).growX().padBottom(7).row();

        Table header = ScreenUI.createTableHeaderRow();
        String[] labels = {"PROFISSIONAL", "NÍVEL", "ESPECIALIDADE", "SALÁRIO/ANO", "CONTRATO", ""};
        for (int column = 0; column < labels.length; column++) {
            boolean text = column == 0 || column == 2;
            marketCell(header, sort.header(game.skin, labels[column], text ? Align.left : Align.center, this::refresh), column);
        }
        panel.add(header).growX().height(34).padBottom(4).row();

        Table content = new Table();
        content.top();
        int index = 0;
        StaffMember holder = club.getStaffMember(selectedRole);
        for (final StaffMember candidate : available) {
            Table row = ScreenUI.createRow(index++);
            Table person = new Table();
            person.add(ScreenUI.createBoldValue(game.skin, candidate.getName(), StyleFactory.CREME_AGED, Align.left)).growX().left().row();
            HistoricalStaff.Figure figure = HistoricalStaff.find(candidate.getName());
            Label origin = figure == null ? ScreenUI.createSubtitle(game.skin, candidate.getNationality()) : story(figure);
            origin.setWrap(false);
            origin.setEllipsis(true);
            person.add(origin).growX().minWidth(0f).left();
            marketCell(row, person, 0);
            float gain = candidate.getDisplayRating() - holder.getDisplayRating();
            Table level = new Table();
            level.add(stars(candidate.getDisplayRating())).row();
            level.add(difference(Math.abs(gain) < .05f ? "igual ao atual" : (gain > 0 ? "▲ " : "▼ ") + String.format(PT_BR, "%.1f", Math.abs(gain)),
                Math.abs(gain) < .05f ? StyleFactory.TEXT_MUTED : gain > 0 ? ScreenUI.SUCCESS : ScreenUI.DANGER)).padTop(2f);
            marketCell(row, level, 1);
            marketCell(row, ScreenUI.createSubtitle(game.skin, candidate.getSpecialty()), 2);
            long extra = candidate.getAnnualSalary() - holder.getAnnualSalary();
            Table pay = new Table();
            pay.add(ScreenUI.createBoldValue(game.skin, money(candidate.getAnnualSalary()), StyleFactory.SOFT_YELLOW, Align.center)).row();
            pay.add(difference(extra == 0L ? "igual ao atual" : Money.signed(extra), extra > 0L ? ScreenUI.WARNING : extra < 0L ? ScreenUI.SUCCESS : StyleFactory.TEXT_MUTED));
            marketCell(row, pay, 3);
            int years = years(candidate);
            marketCell(row, ScreenUI.createBoldValue(game.skin, years + (years == 1 ? " ano" : " anos"), StyleFactory.CREME_AGED, Align.center), 4);
            TextButton hire = ScreenUI.createInteractiveButton(offseason ? "NEGOCIAR" : "BLOQUEADO", game.skin);
            hire.setName("staff-negotiate-" + candidate.getName());
            hire.getLabel().setFontScale(ScreenUI.TEXT_CAPTION);
            hire.setDisabled(!offseason);
            hire.addListener(new ClickListener() {
                @Override public void clicked(InputEvent e, float x, float y) { if (offseason) offer(candidate); }
            });
            marketCell(row, hire, 5).height(36);
            content.add(row).growX().height(56).padBottom(4).row();
        }
        ScrollPane scroll = new ScrollPane(content, game.skin);
        scroll.setName("staff-market-scroll");
        scroll.setScrollingDisabled(true, false);
        scroll.setFadeScrollBars(false);
        panel.add(scroll).grow().minHeight(0);
        stage.setScrollFocus(scroll);
        return panel;
    }

    /** Comparação com quem ocupa o cargo hoje. */
    private Label difference(String value, Color color) {
        Label label = ScreenUI.createBoldValue(game.skin, value, color, Align.center);
        label.setFontScale(ScreenUI.TEXT_CAPTION);
        return label;
    }

    /** Colunas proporcionais. A soma fica abaixo de 1: o recuo da primeira não pode alargar a linha. */
    private static com.badlogic.gdx.scenes.scene2d.ui.Cell<?> marketCell(Table row, com.badlogic.gdx.scenes.scene2d.Actor actor, int column) {
        float[] shares = {.35f, .11f, .19f, .13f, .08f, .12f};
        com.badlogic.gdx.scenes.scene2d.ui.Cell<?> cell = row.add(actor)
            .width(com.badlogic.gdx.scenes.scene2d.ui.Value.percentWidth(shares[column], row)).padLeft(0).padRight(0);
        return column == 0 ? cell.padLeft(10).padRight(-10) : cell;
    }
    private List<StaffMember> candidates(StaffRole role){return StaffDatabase.getOffseasonCandidates(role,game.league.getCurrentSeason(),game.league.getClubs(),club,20);}
    private void offer(final StaffMember candidate) {
        StaffContractDialog.show(game, club, candidate, starTexture, stage, this::refresh);
    }
    private long annualCost(){long total=0;for(StaffRole role:StaffRole.values())total+=club.getStaffMember(role).getAnnualSalary();return total;}
    private int years(StaffMember member){return Math.max(1,member.getContractEndYear()-game.league.getCurrentSeason());}
    private String specialty(StaffRole role){switch(role){case COACH:return "Desenvolvimento";case SCOUT:return "Jovens";case DEVELOPMENT_DIRECTOR:return "Potencial";case FITNESS_COACH:return "Recuperação";default:return "Lesões";}}
    private String systemImpact(StaffRole role,int stars){switch(role){case COACH:return String.format(PT_BR,"Tática e desempenho: %+.1f%%",(io.github.some_example_name.model.StaffImpact.coachPerformance(stars)-1d)*100d);case SCOUT:return String.format(PT_BR,"Scouting: %.1f%% por dia",io.github.some_example_name.model.StaffImpact.scoutingDailyProgress(stars));case DEVELOPMENT_DIRECTOR:return "Evolução e aproveitamento do potencial";case FITNESS_COACH:return String.format(PT_BR,"Desgaste em jogo: %.0f%%",io.github.some_example_name.model.StaffImpact.matchFatigueMultiplier(stars)*100d);default:return String.format(PT_BR,"Risco de lesão: %.0f%%",io.github.some_example_name.model.StaffImpact.injuryRiskMultiplier(stars)*100d);}}
    private Table stars(float rating){return ScreenUI.createStarRating(starTexture,rating,19f);}
    private String money(long value){ return Money.format(value); }
    @Override public void render(float d){Gdx.gl.glClearColor(0,0,0,1);Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);stage.act(d);stage.draw();}@Override public void resize(int w,int h){stage.getViewport().update(w,h,true);}@Override public void pause(){}@Override public void resume(){}@Override public void hide(){io.github.some_example_name.utils.ScrollPositionMemory.capture(stage,getClass().getName());}@Override public void dispose(){stage.dispose();view.dispose();starTexture.dispose();if(crest!=null)crest.dispose();}
}
