package com.lycoris.loconautics.content.dispatcher;

import com.lycoris.loconautics.content.schedule.map.client.FullscreenMapScreen;
import com.lycoris.loconautics.foundation.ui.NoBlurScreen;
import com.lycoris.loconautics.foundation.ui.LiveUi;
import com.lycoris.loconautics.network.packets.dispatcher.DispatcherCommandPacket;
import com.lycoris.loconautics.network.packets.dispatcher.DispatcherRequestPacket;
import com.lycoris.loconautics.network.packets.dispatcher.DispatcherRoutePacket;
import com.lycoris.loconautics.network.packets.dispatcher.DispatcherSignalPacket;
import com.lycoris.loconautics.network.packets.dispatcher.DispatcherSnapshotPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Live dispatcher console. All train state and commands are validated on the server. */
public final class DispatcherScreen extends NoBlurScreen {

    private static final int WIDTH = 520;
    private static final int HEIGHT = 292;
    private static final int PAGE_TRAINS = 0;
    private static final int PAGE_SECTIONS = 1;
    private static final int PAGE_EVENTS = 2;
    private static final int PAGE_ROUTES = 3;

    private final BlockPos pos;
    private List<DispatcherTrainEntry> trains = List.of();
    private List<DispatcherSectionEntry> sections = List.of();
    private List<DispatcherEventEntry> events = List.of();
    private List<DispatcherRouteEntry> routes = List.of();
    private int occupiedSections;
    private int reservedSections;
    private int conflicts;
    private int totalSections;
    private int page = PAGE_TRAINS;
    private int scroll;
    private UUID selectedId;
    private UUID selectedSectionId;
    private String selectedRouteKey;
    private int refreshTicks;
    private long lastSnapshotNanos;
    private float panelScale = 1;
    private int panelLeft, panelTop;
    private Button holdButton;
    private Button releaseButton;
    private Button routePlannerButton;

    private DispatcherScreen(DispatcherSnapshotPacket packet) {
        super(Component.translatable("gui.loconautics.dispatcher.title"));
        pos = packet.pos();
        accept(packet);
    }

    public static void update(DispatcherSnapshotPacket packet) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.screen instanceof DispatcherScreen screen && screen.pos.equals(packet.pos())) {
            screen.accept(packet);
        }
    }

    public static void open(DispatcherSnapshotPacket packet) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.screen instanceof DispatcherScreen screen && screen.pos.equals(packet.pos())) {
            screen.accept(packet);
        } else {
            minecraft.setScreen(new DispatcherScreen(packet));
        }
    }

    private void accept(DispatcherSnapshotPacket packet) {
        lastSnapshotNanos = System.nanoTime();
        trains = new ArrayList<>(packet.trains());
        sections = new ArrayList<>(packet.sections());
        events = new ArrayList<>(packet.events());
        routes = new ArrayList<>(packet.routes());
        occupiedSections = packet.occupiedSections();
        reservedSections = packet.reservedSections();
        conflicts = packet.conflicts();
        totalSections = packet.totalSections();
        if (selectedId != null && trains.stream().noneMatch(t -> t.id().equals(selectedId))) {
            selectedId = null;
        }
        if (selectedSectionId != null && sections.stream().noneMatch(s -> s.id().equals(selectedSectionId))) {
            selectedSectionId = null;
        }
        if (selectedRouteKey != null && routes.stream().noneMatch(r -> routeKey(r).equals(selectedRouteKey))) {
            selectedRouteKey = null;
        }
        int maxScroll = switch (page) {
            case PAGE_SECTIONS -> Math.max(0, sections.size() - 7);
            case PAGE_TRAINS -> Math.max(0, visibleTrains().size() - 8);
            case PAGE_ROUTES -> Math.max(0, routes.size() - 7);
            case PAGE_EVENTS -> Math.max(0, events.size() - 7);
            default -> 0;
        };
        scroll = Math.min(scroll, maxScroll);
        updateCommands();
    }

    @Override
    protected void init() {
        panelScale = Math.max(0.01f, Math.min(1f, Math.min((width - 8f) / WIDTH, (height - 8f) / HEIGHT)));
        panelLeft = Math.round((width - WIDTH * panelScale) / 2);
        panelTop = Math.round((height - HEIGHT * panelScale) / 2);
        int left = 0;
        int top = 0;
        addRenderableWidget(Button.builder(Component.translatable("gui.loconautics.dispatcher.tab_trains"),
                        button -> { page = PAGE_TRAINS; scroll = 0; updateCommands(); })
                .bounds(left + 14, top + 39, 82, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.loconautics.dispatcher.tab_sections"),
                        button -> { page = PAGE_SECTIONS; scroll = 0; updateCommands(); })
                .bounds(left + 100, top + 39, 82, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.loconautics.dispatcher.tab_routes"),
                        button -> { page = PAGE_ROUTES; scroll = 0; updateCommands(); })
                .bounds(left + 186, top + 39, 82, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.loconautics.dispatcher.tab_events"),
                        button -> { page = PAGE_EVENTS; scroll = 0; updateCommands(); })
                .bounds(left + 272, top + 39, 82, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.loconautics.dispatcher.network_map"),
                        button -> openNetworkMap())
                .bounds(left + 358, top + 39, 42, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.loconautics.dispatcher.refresh"),
                        button -> requestRefresh())
                .bounds(left + WIDTH - 116, top + 39, 102, 20).build());
        holdButton = addRenderableWidget(Button.builder(Component.translatable("gui.loconautics.dispatcher.hold"),
                        button -> sendCommand(true))
                .bounds(left + 14, top + HEIGHT - 31, 108, 20).build());
        releaseButton = addRenderableWidget(Button.builder(Component.translatable("gui.loconautics.dispatcher.release"),
                        button -> sendCommand(false))
                .bounds(left + 128, top + HEIGHT - 31, 108, 20).build());
        routePlannerButton = addRenderableWidget(Button.builder(Component.translatable("gui.loconautics.route_planner.open"),
                        button -> Minecraft.getInstance().setScreen(new DispatcherRoutePlannerScreen(this, pos)))
                .bounds(left + 252, top + HEIGHT - 31, 156, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.loconautics.dispatcher.close"),
                        button -> onClose())
                .bounds(left + WIDTH - 94, top + HEIGHT - 31, 80, 20).build());
        updateCommands();
    }

    private void openNetworkMap() {
        Minecraft.getInstance().setScreen(new FullscreenMapScreen(this, (edge, distance) -> { },
                pos, trains, sections, routes, lastSnapshotNanos));
    }

    private void requestRefresh() {
        if (Minecraft.getInstance().getConnection() != null) {
            PacketDistributor.sendToServer(new DispatcherRequestPacket(pos));
        }
    }

    private void sendCommand(boolean hold) {
        if (page == PAGE_EVENTS || commandBlockReason() != null) return;
        if (page == PAGE_ROUTES) {
            DispatcherRouteEntry selected = selectedRoute();
            if (selected == null) return;
            // Primary action advances to the next branch; secondary action restores automatic routing.
            PacketDistributor.sendToServer(new DispatcherRoutePacket(pos, selected.dimension(), selected.pos(), !hold));
            return;
        }
        if (page == PAGE_SECTIONS) {
            DispatcherSectionEntry selected = selectedSection();
            if (selected == null) return;
            PacketDistributor.sendToServer(new DispatcherSignalPacket(pos, selected.id(), hold));
            return;
        }
        DispatcherTrainEntry selected = selectedTrain();
        if (selected == null) return;
        PacketDistributor.sendToServer(new DispatcherCommandPacket(pos, selected.id(), hold));
    }

    private DispatcherSectionEntry selectedSection() {
        if (selectedSectionId == null) return null;
        return sections.stream().filter(s -> s.id().equals(selectedSectionId)).findFirst().orElse(null);
    }

    private static String routeKey(DispatcherRouteEntry route) {
        return route.dimension() + ":" + route.pos().asLong();
    }

    private DispatcherRouteEntry selectedRoute() {
        if (selectedRouteKey == null) return null;
        return routes.stream().filter(r -> routeKey(r).equals(selectedRouteKey)).findFirst().orElse(null);
    }

    private DispatcherTrainEntry selectedTrain() {
        if (selectedId == null) return null;
        return trains.stream().filter(t -> t.id().equals(selectedId)).findFirst().orElse(null);
    }

    private List<DispatcherTrainEntry> visibleTrains() {
        return trains == null ? List.of() : trains;
    }

    private String commandBlockReason() {
        if (page == PAGE_EVENTS) return null;
        if (isStale() || Minecraft.getInstance().getConnection() == null)
            return "gui.loconautics.ui.no_connection";
        if (page == PAGE_ROUTES && selectedRoute() != null) {
            return selectedRoute().state() == DispatcherRouteEntry.ROUTE_LOCKED
                    ? "gui.loconautics.route_planner.status.route_conflict" : null;
        }
        if (page == PAGE_SECTIONS && selectedSection() != null) return null;
        if (page == PAGE_TRAINS) {
            DispatcherTrainEntry selected = selectedTrain();
            if (selected != null) return "loconautics".equals(selected.type())
                    ? null : "gui.loconautics.dispatcher.create_hold_unsupported";
        }
        return "gui.loconautics.dispatcher.select_target";
    }

    private boolean isStale() { return LiveUi.isStale(lastSnapshotNanos); }

    private void updateCommands() {
        if (holdButton != null) {
            boolean sectionsPage = page == PAGE_SECTIONS;
            boolean routesPage = page == PAGE_ROUTES;
            routePlannerButton.visible = routesPage;
            routePlannerButton.active = routesPage && !isStale();
            holdButton.setMessage(Component.translatable(routesPage
                    ? "gui.loconautics.dispatcher.next_branch"
                    : sectionsPage ? "gui.loconautics.dispatcher.close_signal"
                    : "gui.loconautics.dispatcher.hold"));
            releaseButton.setMessage(Component.translatable(routesPage
                    ? "gui.loconautics.dispatcher.automatic_route"
                    : sectionsPage ? "gui.loconautics.dispatcher.open_signal"
                    : "gui.loconautics.dispatcher.release"));
            holdButton.visible = page != PAGE_EVENTS;
            releaseButton.visible = holdButton.visible;
            holdButton.active = holdButton.visible && commandBlockReason() == null;
            releaseButton.active = holdButton.active;
        }
    }

    @Override
    public void tick() {
        super.tick();
        updateCommands();
        if (++refreshTicks >= 20) {
            refreshTicks = 0;
            requestRefresh();
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    protected void renderBlurredBackground(float partialTick) {
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        int left = 0;
        int top = 0;
        graphics.fill(0, 0, width, height, 0xB9000000);
        graphics.pose().pushPose();
        graphics.pose().translate(panelLeft, panelTop, 0);
        graphics.pose().scale(panelScale, panelScale, 1);
        graphics.fill(left, top, left + WIDTH, top + HEIGHT, 0xF0101921);
        graphics.fill(left, top, left + WIDTH, top + 4, 0xFF48B8C6);
        graphics.fill(left + 8, top + 8, left + WIDTH - 8, top + HEIGHT - 8, 0xFF182631);
        String status = LiveUi.snapshotStatus(lastSnapshotNanos).getString();
        graphics.drawString(font, fit(title.getString(), WIDTH - 40 - font.width(status)), left + 15, top + 15, 0xFFF0F7FA, false);
        graphics.drawString(font, status, WIDTH - 15 - font.width(status), 17,
                isStale() ? 0xFFFFC66D : 0xFF75D5A4, false);

        renderTabContent(graphics, left, top, mouseX, mouseY);
        renderListCount(graphics, left, top);
        renderSelectedFooter(graphics, left, top);
        super.render(graphics, (int) Math.floor((mouseX - panelLeft) / panelScale),
                (int) Math.floor((mouseY - panelTop) / panelScale), partialTick);
        graphics.pose().popPose();
    }

    private void renderTabContent(GuiGraphics graphics, int left, int top, int mouseX, int mouseY) {
        if (page == PAGE_TRAINS) renderTrains(graphics, left, top, mouseX, mouseY);
        else if (page == PAGE_SECTIONS) renderSections(graphics, left, top);
        else if (page == PAGE_ROUTES) renderRoutes(graphics, left, top);
        else renderEvents(graphics, left, top);
    }

    private void renderTrains(GuiGraphics graphics, int left, int top, int mouseX, int mouseY) {
        int x = left + 14;
        int y = top + 67;
        graphics.fill(x, y, left + WIDTH - 14, y + 18, 0xFF253744);
        graphics.drawString(font, Component.translatable("gui.loconautics.dispatcher.col_name"), x + 7, y + 5, 0xFF8FAAB9, false);
        graphics.drawString(font, Component.translatable("gui.loconautics.dispatcher.col_speed"), left + 270, y + 5, 0xFF8FAAB9, false);
        graphics.drawString(font, Component.translatable("gui.loconautics.dispatcher.col_position"), left + 338, y + 5, 0xFF8FAAB9, false);
        graphics.drawString(font, Component.translatable("gui.loconautics.dispatcher.col_state"), left + 422, y + 5, 0xFF8FAAB9, false);

        List<DispatcherTrainEntry> rows = visibleTrains();
        int visible = Math.min(8, Math.max(0, rows.size() - scroll));
        for (int i = 0; i < visible; i++) {
            DispatcherTrainEntry train = rows.get(scroll + i);
            int rowY = y + 20 + i * 19;
            boolean selected = train.id().equals(selectedId);
            int bg = selected ? 0xFF344E5E : (i % 2 == 0 ? 0xFF1D2B35 : 0xFF202F3A);
            graphics.fill(x, rowY, left + WIDTH - 14, rowY + 18, bg);
            int typeColor = "create".equals(train.type()) ? 0xFFFFC56A : 0xFF70CED4;
            String tag = "create".equals(train.type()) ? "CREATE" : "LOCO";
            graphics.drawString(font, tag, x + 5, rowY + 5, typeColor, false);
            graphics.drawString(font, fit(train.name(), 194), x + 54, rowY + 5, 0xFFEAF2F6, false);
            String speed = LiveUi.speed(train.speed()).getString();
            graphics.drawString(font, fit(speed, 64), left + 270, rowY + 5, 0xFFD6E6EC, false);
            String location = train.x() + ", " + train.z();
            graphics.drawString(font, fit(location, 80), left + 338, rowY + 5, 0xFFB8CBD4, false);
            graphics.drawString(font, fit(stateLabel(train.state()), 80), left + 422, rowY + 5,
                    stateColor(train.state()), false);
        }
        if (rows.isEmpty()) {
            graphics.drawCenteredString(font, Component.translatable("gui.loconautics.dispatcher.no_trains"),
                    left + WIDTH / 2, y + 92, 0xFF9DB0BA);
        }
    }

    private void renderSections(GuiGraphics graphics, int left, int top) {
        int x = left + 14;
        int y = top + 64;
        graphics.drawString(font, Component.translatable("gui.loconautics.dispatcher.sections_summary",
                        totalSections, occupiedSections, reservedSections, conflicts),
                x, y, 0xFFB8C9D1, false);
        y = top + 80;
        graphics.fill(x, y, left + WIDTH - 14, y + 18, 0xFF253744);
        graphics.drawString(font, Component.translatable("gui.loconautics.dispatcher.col_section"), x + 7, y + 5, 0xFF8FAAB9, false);
        graphics.drawString(font, Component.translatable("gui.loconautics.dispatcher.col_trains"), left + 170, y + 5, 0xFF8FAAB9, false);
        graphics.drawString(font, Component.translatable("gui.loconautics.dispatcher.col_state"), left + 360, y + 5, 0xFF8FAAB9, false);
        graphics.drawString(font, Component.translatable("gui.loconautics.dispatcher.col_position"), left + 430, y + 5, 0xFF8FAAB9, false);

        int visible = Math.min(7, Math.max(0, sections.size() - scroll));
        for (int i = 0; i < visible; i++) {
            DispatcherSectionEntry section = sections.get(scroll + i);
            int rowY = y + 20 + i * 19;
            boolean selected = section.id().equals(selectedSectionId);
            int bg = selected ? 0xFF344E5E : (i % 2 == 0 ? 0xFF1D2B35 : 0xFF202F3A);
            graphics.fill(x, rowY, left + WIDTH - 14, rowY + 18, bg);
            String idLabel = section.id().toString().substring(0, 8)
                    + (section.held() ? " *" : "");
            graphics.drawString(font, idLabel, x + 5, rowY + 5, 0xFFEAF2F6, false);
            graphics.drawString(font, fit(section.trains().isEmpty() ? "—" : section.trains(), 185),
                    left + 170, rowY + 5, 0xFFD6E6EC, false);
            graphics.drawString(font, fit(sectionStateLabel(section.state()), 66), left + 360, rowY + 5,
                    sectionStateColor(section.state()), false);
            graphics.drawString(font, fit(section.x() + ", " + section.z(), 72), left + 430, rowY + 5, 0xFFB8CBD4, false);
        }
        if (sections.isEmpty()) {
            graphics.drawCenteredString(font, Component.translatable("gui.loconautics.dispatcher.no_sections"),
                    left + WIDTH / 2, y + 80, 0xFF9DB0BA);
        }
    }

    private void renderRoutes(GuiGraphics graphics, int left, int top) {
        int x = left + 14;
        int y = top + 64;
        graphics.drawString(font, Component.translatable("gui.loconautics.dispatcher.routes_summary", routes.size()),
                x, y, 0xFFB8C9D1, false);
        y = top + 80;
        graphics.fill(x, y, left + WIDTH - 14, y + 18, 0xFF253744);
        graphics.drawString(font, Component.translatable("gui.loconautics.dispatcher.col_switch"),
                x + 7, y + 5, 0xFF8FAAB9, false);
        graphics.drawString(font, Component.translatable("gui.loconautics.dispatcher.col_target"),
                left + 205, y + 5, 0xFF8FAAB9, false);
        graphics.drawString(font, Component.translatable("gui.loconautics.dispatcher.col_state"),
                left + 350, y + 5, 0xFF8FAAB9, false);
        int visible = Math.min(7, Math.max(0, routes.size() - scroll));
        for (int i = 0; i < visible; i++) {
            DispatcherRouteEntry route = routes.get(scroll + i);
            int rowY = y + 20 + i * 19;
            boolean selected = routeKey(route).equals(selectedRouteKey);
            int bg = selected ? 0xFF344E5E : (i % 2 == 0 ? 0xFF1D2B35 : 0xFF202F3A);
            graphics.fill(x, rowY, left + WIDTH - 14, rowY + 18, bg);
            String location = route.pos().getX() + ", " + route.pos().getY() + ", " + route.pos().getZ();
            graphics.drawString(font, fit(location, 178), x + 5, rowY + 5, 0xFFEAF2F6, false);
            graphics.drawString(font, fit(route.target().isEmpty() ? "—" : route.target(), 140),
                    left + 205, rowY + 5, 0xFFD6E6EC, false);
            graphics.drawString(font, fit(routeStateLabel(route), 152), left + 350, rowY + 5,
                    routeStateColor(route.state()), false);
        }
        if (routes.isEmpty()) {
            graphics.drawCenteredString(font, Component.translatable("gui.loconautics.dispatcher.no_routes"),
                    left + WIDTH / 2, y + 80, 0xFF9DB0BA);
        }
    }

    private String routeStateLabel(DispatcherRouteEntry route) {
        return Component.translatable(switch (route.state()) {
            case DispatcherRouteEntry.AUTOMATIC -> "gui.loconautics.dispatcher.route_auto";
            case DispatcherRouteEntry.FORCED -> "gui.loconautics.dispatcher.route_forced";
            case DispatcherRouteEntry.ROUTE_LOCKED -> "gui.loconautics.route_planner.locked";
            case DispatcherRouteEntry.TRAIN_RESERVED -> "gui.loconautics.dispatcher.route_train_reserved";
            default -> "gui.loconautics.dispatcher.route_unbound";
        }).getString();
    }

    private int routeStateColor(int state) {
        return switch (state) {
            case DispatcherRouteEntry.AUTOMATIC -> 0xFF75D5A4;
            case DispatcherRouteEntry.FORCED -> 0xFFFFC66D;
            case DispatcherRouteEntry.ROUTE_LOCKED -> 0xFF74DDB6;
            case DispatcherRouteEntry.TRAIN_RESERVED -> 0xFF79C8E5;
            default -> 0xFF9FB2BC;
        };
    }

    private void renderEvents(GuiGraphics graphics, int left, int top) {
        int x = left + 16;
        int y = top + 76;
        if (events.isEmpty()) {
            graphics.drawString(font, Component.translatable("gui.loconautics.dispatcher.no_events"),
                    x, y, 0xFF75D5A4, false);
        } else {
            int shown = Math.min(7, Math.max(0, events.size() - scroll));
            for (int i = 0; i < shown; i++) {
                DispatcherEventEntry event = events.get(scroll + i);
                int color = switch (event.kind()) {
                    case DispatcherJournal.CONFLICT, DispatcherJournal.DERAIL, DispatcherJournal.SPAD -> 0xFFFF6060;
                    case DispatcherJournal.WAITING, DispatcherJournal.SIGNAL_CLOSED -> 0xFFFFC66D;
                    case DispatcherJournal.HELD, DispatcherJournal.SIGNAL_OPENED, DispatcherJournal.RELEASED,
                            DispatcherJournal.ROUTE_CHANGED -> 0xFF75CDE0;
                    default -> 0xFFE7F0F4;
                };
                Component message = Component.translatable(eventLang(event.kind()), event.subject())
                        .append("  ")
                        .append(Component.translatable("gui.loconautics.dispatcher.event_age",
                                Math.max(0, event.ageTicks() / 20)));
                drawEvent(graphics, x, y + i * 23, color, message);
            }
        }
    }

    private void renderListCount(GuiGraphics graphics, int left, int top) {
        int count = page == PAGE_EVENTS ? events.size() : rowCount();
        int cap = switch (page) {
            case PAGE_SECTIONS -> DispatcherSnapshotPacket.MAX_SECTIONS;
            case PAGE_EVENTS -> DispatcherSnapshotPacket.MAX_EVENTS;
            case PAGE_ROUTES -> DispatcherSnapshotPacket.MAX_ROUTES;
            default -> DispatcherSnapshotPacket.MAX_TRAINS;
        };
        int shown = page == PAGE_TRAINS ? 8 : 7;
        String range = count == 0 ? "0" : (scroll + 1) + "–" + Math.min(count, scroll + shown) + " / " + count;
        if (page == PAGE_SECTIONS && totalSections > count) {
            range = Component.translatable("gui.loconautics.dispatcher.partial_count", range, totalSections).getString();
        } else if (count == cap) {
            range = Component.translatable("gui.loconautics.dispatcher.at_limit", range).getString();
        }
        int y = top + 241;
        graphics.drawString(font, range, left + WIDTH - 14 - font.width(range), y, 0xFF8FAAB9, false);
        String key = page == PAGE_EVENTS ? "gui.loconautics.dispatcher.events_hint" : "gui.loconautics.dispatcher.select_hint";
        graphics.drawString(font, fit(Component.translatable(key).getString(), WIDTH - 40 - font.width(range)),
                left + 14, y, 0xFF9EB4C0, false);
    }

    private static String eventLang(int kind) {
        return switch (kind) {
            case DispatcherJournal.CONFLICT -> "gui.loconautics.dispatcher.event_conflict_section";
            case DispatcherJournal.DERAIL -> "gui.loconautics.dispatcher.event_derailed";
            case DispatcherJournal.WAITING -> "gui.loconautics.dispatcher.event_waiting";
            case DispatcherJournal.HELD -> "gui.loconautics.dispatcher.event_held";
            case DispatcherJournal.RELEASED -> "gui.loconautics.dispatcher.event_released";
            case DispatcherJournal.SIGNAL_CLOSED -> "gui.loconautics.dispatcher.event_signal_closed";
            case DispatcherJournal.SIGNAL_OPENED -> "gui.loconautics.dispatcher.event_signal_opened";
            case DispatcherJournal.SPAD -> "gui.loconautics.dispatcher.event_spad";
            case DispatcherJournal.ROUTE_CHANGED -> "gui.loconautics.dispatcher.event_route_changed";
            default -> "gui.loconautics.dispatcher.event_held";
        };
    }

    private void drawEvent(GuiGraphics graphics, int x, int y, int color, Component message) {
        graphics.fill(x, y, x + 4, y + 15, color);
        graphics.drawString(font, fit(message.getString(), WIDTH - 46), x + 12, y + 3, 0xFFE7F0F4, false);
    }

    private void renderSelectedFooter(GuiGraphics graphics, int left, int top) {
        if (page == PAGE_EVENTS) return;
        String reason = commandBlockReason();
        String details = reason == null ? "" : Component.translatable(reason).getString();
        String target = switch (page) {
            case PAGE_TRAINS -> selectedTrain() == null ? "" : selectedTrain().name();
            case PAGE_SECTIONS -> selectedSection() == null ? "" : selectedSection().id().toString().substring(0, 8);
            case PAGE_ROUTES -> selectedRoute() == null ? "" : selectedRoute().pos().toShortString();
            default -> "";
        };
        if (reason == null)
            details = Component.translatable("gui.loconautics.dispatcher.command_target", target).getString();
        graphics.drawString(font, fit(details, WIDTH - 28), left + 14, top + HEIGHT - 41,
                reason == null ? 0xFFB9DCE9 : 0xFFFFC66D, false);
    }

    private String sectionStateLabel(int state) {
        return Component.translatable(switch (state) {
            case DispatcherSectionEntry.OCCUPIED -> "gui.loconautics.dispatcher.section_occupied";
            case DispatcherSectionEntry.RESERVED -> "gui.loconautics.dispatcher.section_reserved";
            case DispatcherSectionEntry.CONFLICT -> "gui.loconautics.dispatcher.section_conflict";
            default -> "gui.loconautics.dispatcher.section_clear";
        }).getString();
    }

    private int sectionStateColor(int state) {
        return switch (state) {
            case DispatcherSectionEntry.OCCUPIED -> 0xFFFFC66D;
            case DispatcherSectionEntry.RESERVED -> 0xFF79C8E5;
            case DispatcherSectionEntry.CONFLICT -> 0xFFFF6464;
            default -> 0xFF69D49A;
        };
    }

    private String stateLabel(int state) {
        return Component.translatable(switch (state) {
            case DispatcherTrainEntry.MOVING -> "gui.loconautics.dispatcher.state_moving";
            case DispatcherTrainEntry.WAITING -> "gui.loconautics.dispatcher.state_waiting";
            case DispatcherTrainEntry.DERAILED -> "gui.loconautics.dispatcher.state_derailed";
            case DispatcherTrainEntry.DISPATCH_HELD -> "gui.loconautics.dispatcher.state_held";
            default -> "gui.loconautics.dispatcher.state_stopped";
        }).getString();
    }

    private int stateColor(int state) {
        return switch (state) {
            case DispatcherTrainEntry.MOVING -> 0xFF82D7A8;
            case DispatcherTrainEntry.WAITING -> 0xFFFFC66D;
            case DispatcherTrainEntry.DERAILED -> 0xFFFF6464;
            case DispatcherTrainEntry.DISPATCH_HELD -> 0xFF76CDE1;
            default -> 0xFF9FB2BC;
        };
    }

    private String fit(String text, int pixels) { return LiveUi.fit(font, text, pixels); }

    private int rowCount() {
        return switch (page) {
            case PAGE_TRAINS -> trains.size();
            case PAGE_SECTIONS -> sections.size();
            case PAGE_ROUTES -> routes.size();
            default -> 0;
        };
    }

    private int selectedRow() {
        for (int i = 0; i < rowCount(); i++) {
            if (switch (page) {
                case PAGE_TRAINS -> trains.get(i).id().equals(selectedId);
                case PAGE_SECTIONS -> sections.get(i).id().equals(selectedSectionId);
                case PAGE_ROUTES -> routeKey(routes.get(i)).equals(selectedRouteKey);
                default -> false;
            }) return i;
        }
        return -1;
    }

    private boolean selectRow(int index) {
        if (index < 0 || index >= rowCount()) return false;
        switch (page) {
            case PAGE_TRAINS -> selectedId = trains.get(index).id();
            case PAGE_SECTIONS -> selectedSectionId = sections.get(index).id();
            case PAGE_ROUTES -> selectedRouteKey = routeKey(routes.get(index));
        }
        updateCommands();
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        if (rowCount() > 0 && (key == org.lwjgl.glfw.GLFW.GLFW_KEY_UP || key == org.lwjgl.glfw.GLFW.GLFW_KEY_DOWN)) {
            int previous = selectedRow();
            int step = key == org.lwjgl.glfw.GLFW.GLFW_KEY_DOWN ? 1 : -1;
            int next = previous < 0 ? scroll : Math.max(0, Math.min(rowCount() - 1, previous + step));
            if (selectRow(next)) {
                int visible = page == PAGE_TRAINS ? 8 : 7;
                scroll = Math.min(next, Math.max(scroll, next - visible + 1));
                return true;
            }
        }
        return super.keyPressed(key, scanCode, modifiers);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        double x = (mouseX - panelLeft) / panelScale;
        double y = (mouseY - panelTop) / panelScale;
        int first = page == PAGE_TRAINS ? 87 : 100;
        int visible = page == PAGE_TRAINS ? 8 : 7;
        if (button == 0 && x >= 14 && x < WIDTH - 14 && y >= first && y < first + visible * 19
                && selectRow(scroll + (int) ((y - first) / 19))) return true;
        return super.mouseClicked(x, y, button);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        return super.mouseReleased((mouseX - panelLeft) / panelScale, (mouseY - panelTop) / panelScale, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (page == PAGE_TRAINS) {
            scroll = Math.max(0, Math.min(Math.max(0, visibleTrains().size() - 8), scroll - (int) Math.signum(scrollY)));
            return true;
        }
        if (page == PAGE_SECTIONS) {
            scroll = Math.max(0, Math.min(Math.max(0, sections.size() - 7), scroll - (int) Math.signum(scrollY)));
            return true;
        }
        if (page == PAGE_ROUTES) {
            scroll = Math.max(0, Math.min(Math.max(0, routes.size() - 7), scroll - (int) Math.signum(scrollY)));
            return true;
        }
        if (page == PAGE_EVENTS) {
            scroll = Math.max(0, Math.min(Math.max(0, events.size() - 7), scroll - (int) Math.signum(scrollY)));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

}
