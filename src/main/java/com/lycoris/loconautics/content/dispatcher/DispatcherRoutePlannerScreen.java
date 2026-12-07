package com.lycoris.loconautics.content.dispatcher;

import com.lycoris.loconautics.content.dispatcher.DispatcherRoutes.*;
import com.lycoris.loconautics.foundation.ui.LiveUi;
import com.lycoris.loconautics.foundation.ui.NoBlurScreen;
import com.lycoris.loconautics.network.packets.dispatcher.DispatcherPlanRequest;
import com.lycoris.loconautics.network.packets.dispatcher.DispatcherPlanResponse;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.*;

/** Keyboard-accessible route console with explicit preview and confirmation. */
public final class DispatcherRoutePlannerScreen extends NoBlurScreen {
    private static final String KEY = "gui.loconautics.route_planner.";
    private static final int FG = 0xFFE9F3F6, DIM = 0xFFA5B9C9, GOOD = 0xFF74DDB6, WARN = 0xFFFFC881;
    private final DispatcherScreen parent;
    private final BlockPos terminal;
    private final UUID session = UUID.randomUUID();
    private List<Choice> signals = List.of(), stations = List.of(), active = List.of();
    private Choice signal, station, selectedActive;
    private Reply result;
    private boolean listReady, limited, pending;
    private long sentAt, previewAt;
    private int serial, tab, offset, noteOffset;
    private String search = "";
    private int left, top, w, h, rows, noteRows;
    private boolean compact;
    private final List<Button> choices = new ArrayList<>();
    private Button prev, next, preview, confirm, release, reload, showMore;
    private EditBox filter;
    private List<Choice> visible = List.of();

    DispatcherRoutePlannerScreen(DispatcherScreen parent, BlockPos terminal) {
        super(t("title"));
        this.parent = parent;
        this.terminal = terminal;
    }

    public static void receive(DispatcherPlanResponse packet) {
        if (Minecraft.getInstance().screen instanceof DispatcherRoutePlannerScreen screen
                && screen.pending && screen.session.equals(packet.session()) && screen.serial == packet.serial())
            screen.accept(packet.reply());
    }

    @Override protected void init() {
        w = Math.min(width - 8, 570); h = Math.min(height - 8, 340);
        left = (width - w) / 2; top = (height - h) / 2;
        int gutter = 8, content = w - 2 * gutter;
        int leftWidth = content / 2 - 4;
        int rightX = left + gutter + leftWidth + 8;
        int rightWidth = content - leftWidth - 8;
        rows = Math.max(0, Math.min(9, (h - 140) / 20));
        noteRows = Math.max(0, Math.min(10, (h - 160) / 11));
        compact = h < 184;
        if (compact) rows = Math.max(0, (h - 128) / 18);
        choices.clear();
        int tabW = (content - 8) / 3;
        for (int i = 0; i < 3; i++) {
            int target = i;
            button(t(switch (i) { case 0 -> "signals"; case 1 -> "stations"; default -> "active"; }),
                    left + gutter + i * (tabW + 4), top + 25, tabW, () -> switchTab(target));
        }
        filter = addRenderableWidget(new EditBox(font, left + gutter, top + (compact ? 61 : 64), leftWidth, 18, t("search")));
        filter.setMaxLength(72);
        filter.setHint(t("search"));
        filter.setValue(search);
        filter.setResponder(text -> { search = text; offset = 0; updateWidgets(); });
        for (int i = 0; i < rows; i++) {
            int row = i;
            choices.add(button(Component.empty(), left + gutter, top + (compact ? 81 + i * 18 : 87 + i * 20), leftWidth, () -> choose(row)));
        }
        int y = top + h - 48;
        prev = button(Component.literal("‹"), left + gutter, y, 22, () -> scroll(-Math.max(1, rows)));
        next = button(Component.literal("›"), left + gutter + leftWidth - 22, y, 22, () -> scroll(Math.max(1, rows)));
        showMore = button(t("more"), rightX, y, rightWidth, () -> {
            if (result == null || noteRows < 1) return;
            int count = result.notes().size();
            noteOffset = noteOffset + noteRows < count ? noteOffset + noteRows : 0;
        });
        int actionWidth = Math.max(1, (content - 12) / 4);
        int bottom = top + h - 24;
        preview = button(t("check"), left + gutter, bottom, actionWidth, () -> send(Action.PREVIEW, null));
        confirm = button(t("set"), left + gutter + actionWidth + 4, bottom, actionWidth,
                () -> send(Action.SET, result == null ? null : result.token()));
        release = button(t("release"), left + gutter + actionWidth + 4, bottom, actionWidth,
                () -> send(Action.RELEASE, selectedActive == null ? null : selectedActive.id()));
        reload = button(t("reload"), left + gutter + (actionWidth + 4) * 2, bottom, actionWidth,
                () -> send(Action.LIST, null));
        button(t("back"), left + gutter + (actionWidth + 4) * 3, bottom, actionWidth, this::onClose);
        updateWidgets();
        if (!listReady && !pending && serial == 0) send(Action.LIST, null);
    }

    private Button button(Component label, int x, int y, int width, Runnable action) {
        Component shortLabel = Component.literal(LiveUi.fit(font, label.getString(), Math.max(0, width - 8)));
        Button widget = addRenderableWidget(Button.builder(shortLabel, b -> action.run()).bounds(x, y, width, 18).build());
        widget.setTooltip(Tooltip.create(label));
        return widget;
    }
    private void switchTab(int tab) {
        this.tab = tab; offset = 0;
        filter.setValue("");
        updateWidgets();
    }
    private void choose(int row) {
        if (pending || offset + row >= visible.size()) return;
        Choice value = visible.get(offset + row);
        if (tab == 0) signal = value;
        if (tab == 1) station = value;
        if (tab == 2) selectedActive = value;
        result = null; noteOffset = 0;
        if (tab == 0 && station == null) switchTab(1);
        else updateWidgets();
    }
    private void scroll(int delta) { offset += delta; updateWidgets(); }
    @Override public boolean mouseScrolled(double x, double y, double dx, double dy) {
        if (x >= left + 8 && x < left + w / 2 && y >= top + 86 && y < top + h - 49 && dy != 0) {
            scroll(dy > 0 ? -1 : 1); return true;
        }
        return super.mouseScrolled(x, y, dx, dy);
    }

    private void send(Action action, UUID proof) {
        if (pending || (action == Action.SET && (!freshPreview() || proof == null))) return;
        pending = true; sentAt = System.nanoTime(); noteOffset = 0;
        PacketDistributor.sendToServer(new DispatcherPlanRequest(terminal, session, ++serial, action,
                signal == null ? null : signal.id(), signal != null && signal.side(), station == null ? null : station.id(), proof));
        result = null;
        updateWidgets();
    }
    private void accept(Reply reply) {
        pending = false; result = reply; noteOffset = 0;
        if (reply.token() != null) previewAt = System.nanoTime();
        if (Set.of("list", "set", "released").contains(reply.status())) {
            signals = reply.signals(); stations = reply.stations(); active = reply.active();
            listReady = true; limited = reply.catalogLimited();
            signal = match(signals, signal); station = match(stations, station); selectedActive = match(active, selectedActive);
            if (reply.status().equals("set")) switchTab(2);
        }
        updateWidgets();
    }
    private static Choice match(List<Choice> choices, Choice old) {
        if (old == null) return null;
        return choices.stream().filter(c -> c.id().equals(old.id()) && c.side() == old.side()).findFirst().orElse(null);
    }
    private boolean freshPreview() {
        return result != null && result.token() != null && System.nanoTime() - previewAt < 9_000_000_000L;
    }
    @Override public void tick() {
        if (pending && System.nanoTime() - sentAt > 5_000_000_000L) {
            pending = false;
            result = new Reply("timeout", null, 0, 0, 0, List.of(), List.of(), List.of(), List.of(), false);
            updateWidgets();
        }
        if (confirm != null) confirm.active = confirm.visible && !pending && freshPreview();
    }

    private void updateWidgets() {
        if (filter == null || prev == null || reload == null) return;
        List<Choice> source = tab == 0 ? signals : tab == 1 ? stations : active;
        String query = search.strip().toLowerCase(Locale.ROOT);
        visible = query.isEmpty() ? source : source.stream().filter(c -> label(c, tab).getString()
                .toLowerCase(Locale.ROOT).contains(query)).toList();
        offset = Math.clamp(offset, 0, Math.max(0, visible.size() - rows));
        Choice chosen = tab == 0 ? signal : tab == 1 ? station : selectedActive;
        for (int i = 0; i < choices.size(); i++) {
            Button button = choices.get(i);
            button.visible = offset + i < visible.size(); button.active = button.visible && !pending;
            if (!button.visible) continue;
            Choice entry = visible.get(offset + i);
            Component full = label(entry, tab);
            String prefix = entry.equals(chosen) ? "✓ " : "";
            button.setMessage(Component.literal(LiveUi.fit(font, prefix + full.getString(), button.getWidth() - 10)));
            button.setTooltip(Tooltip.create(full));
        }
        prev.active = rows > 0 && offset > 0;
        next.active = rows > 0 && offset + rows < visible.size();
        reload.active = !pending;
        preview.visible = tab != 2;
        preview.active = preview.visible && signal != null && station != null && !pending;
        confirm.visible = tab != 2;
        confirm.active = confirm.visible && !pending && freshPreview();
        release.visible = tab == 2;
        release.active = release.visible && selectedActive != null && !pending;
        showMore.visible = result != null && noteRows > 0 && result.notes().size() > noteRows;
    }

    @Override public void render(GuiGraphics g, int mx, int my, float partial) {
        g.fill(0, 0, width, height, 0xBD10161C);
        g.fill(left, top, left + w, top + h, 0xFF18232D);
        g.fill(left, top, left + w, top + 23, 0xFF254854);
        g.drawString(font, title, left + 8, top + 8, FG, false);
        int mid = left + w / 2 + 4, right = w / 2 - 12;
        g.fill(mid - 4, top + 53, mid - 3, top + h - 50, 0xFF45606C);
        g.drawString(font, t(tab == 0 ? "select_signal" : tab == 1 ? "select_station" : "select_active"), left + 8, top + 50, DIM, false);
        if (listReady && visible.isEmpty()) line(g, t("empty"), left + 9, top + 91, w / 2 - 15, DIM);
        if (limited && tab != 2) line(g, t("limited"), left + 33, top + h - 59, w / 2 - 42, WARN);
        g.drawCenteredString(font, visible.isEmpty() || rows == 0 ? "0" : (offset + 1) + "–" + Math.min(visible.size(), offset + rows)
                + " / " + visible.size(), left + w / 4, top + h - 43, DIM);
        line(g, t("source", signal == null ? t("unselected") : label(signal, 0)), mid, top + 52, right, FG);
        line(g, t("destination", station == null ? t("unselected") : label(station, 1)), mid, top + 64, right, FG);
        String status = pending ? "wait" : result == null ? (listReady ? "selection" : "loading")
                : result.token() != null && !freshPreview() ? "expired" : result.status();
        boolean success = Set.of("preview", "set", "released").contains(status);
        Component statusText = t("status." + status);
        Note blocked = result == null ? null : result.notes().stream().filter(n -> n.type().equals("blocker")).findFirst().orElse(null);
        int statusTop = compact ? 78 : 81;
        int statusRows = 0;
        for (var text : font.split(statusText, Math.max(1, right))) {
            if (statusRows == (compact ? 2 : 3)) break;
            g.drawString(font, text, mid, top + statusTop + 11 * statusRows++, success ? GOOD : WARN, false);
        }
        if (compact && blocked != null)
            line(g, Component.literal(blocked.pos().toShortString()), mid, top + statusTop + 22, right, WARN);
        if (result != null) {
            if (result.token() != null) line(g, t("summary", Math.round(result.distance()), result.sections(), result.switches()),
                    mid, top + (compact ? 101 : 115), right, FG);
            for (int i = 0; i < noteRows && noteOffset + i < result.notes().size(); i++) {
                Note note = result.notes().get(noteOffset + i);
                Component text = t("note." + note.type(), note.pos().toShortString(), note.detail());
                line(g, text, mid, top + 127 + i * 11, right, note.type().equals("blocker") ? WARN : DIM);
            }
        }
        super.render(g, mx, my, partial);
        if (mx >= mid && mx < mid + right && my >= top + statusTop && my < top + statusTop + 34) {
            List<Component> tooltip = new ArrayList<>();
            tooltip.add(statusText);
            if (blocked != null) tooltip.add(t("note.blocker", blocked.pos().toShortString(), blocked.detail()));
            if (result != null && result.token() != null)
                tooltip.add(t("summary", Math.round(result.distance()), result.sections(), result.switches()));
            g.renderComponentTooltip(font, tooltip, mx, my);
        }
    }
    private void line(GuiGraphics g, Component line, int x, int y, int max, int color) {
        g.drawString(font, LiveUi.fit(font, line.getString(), Math.max(0, max)), x, y, color, false);
    }
    private static Component label(Choice choice, int tab) {
        return tab == 0 ? t(choice.side() ? "signal_a" : "signal_b", choice.pos().toShortString())
                : t("named", choice.name(), choice.pos().toShortString());
    }
    private static Component t(String key, Object... params) { return Component.translatable(KEY + key, params); }
    @Override public boolean isPauseScreen() { return false; }
    @Override public void onClose() { if (minecraft != null) minecraft.setScreen(parent); }
}
