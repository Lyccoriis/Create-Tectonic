package com.lycoris.tectonic.client.compendium;

import com.lycoris.tectonic.content.compendium.ClaimsRequestPacket;
import com.lycoris.tectonic.content.compendium.CompendiumActionPacket;
import com.lycoris.tectonic.content.compendium.CompendiumMenu;
import com.lycoris.tectonic.content.compendium.book.BookArea;
import com.lycoris.tectonic.content.compendium.book.BookDrill;
import com.lycoris.tectonic.content.compendium.book.BookKey;
import com.lycoris.tectonic.content.compendium.book.BookUpgrade;
import com.lycoris.tectonic.content.compendium.book.BookView;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.sounds.SoundEvents;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

import javax.annotation.Nullable;
import java.util.List;

public class CompendiumScreen extends Screen implements MenuAccess<CompendiumMenu> {
    private static final int BOOK_WIDTH = 350;
    private static final int BOOK_HEIGHT = 228;
    private static final int ORIGIN_X = 5;
    private static final int GUTTER = 167;
    private static final int PAGE_WIDTH = 142;
    private static final int PAGE_TOP = 12;
    private static final int PAGE_HEIGHT = 184;
    private static final int TURN_MILLIS = 200;
    private static final int TOAST_MILLIS = 2400;
    private static final int REBUILD_TICKS = 20;
    private static final int CLAIM_TICKS = 40;
    private static final int TIP_WIDTH = 140;
    private static final int TIP_PAD = 5;

    enum Focus { NONE, FIND, AREA, NOTE }

    private final CompendiumMenu menu;
    final CompendiumViewState state;
    private final BookData data = new BookData();
    private final Pages pages;
    private final AreaMap map;
    private final Sheet chrome = new Sheet();
    private Sheet content = new Sheet();
    private Sheet previous = new Sheet();

    private float scale = 1;
    private int left;
    private int top;
    private int revision = -1;
    private int ticks;
    private boolean dirty = true;
    private long turnStart;
    private boolean turnForward;
    private String toast = "";
    private long toastUntil;
    private Focus focus = Focus.NONE;
    private PageField field;
    boolean confirmTear;
    @Nullable BookDrill undo;
    @Nullable private BookKey openAt;

    public CompendiumScreen(CompendiumMenu menu) {
        super(Component.translatable("item.create_tectonic.tectonic_compendium"));
        this.menu = menu;
        this.state = CompendiumViewState.of(menu.bookId());
        this.openAt = menu.openAt();
        this.pages = new Pages(this);
        this.map = new AreaMap(this);
        if (openAt != null) {
            state.loc = Loc.of(Loc.Kind.CLAIMS, 0);
            state.claim = openAt;
            state.group = 0;
            state.query = "";
        }
    }

    @Override
    public CompendiumMenu getMenu() {
        return menu;
    }

    BookView view() {
        return menu.view();
    }

    BookData data() {
        return data;
    }

    Pages pages() {
        return pages;
    }

    AreaMap map() {
        return map;
    }

    Focus focus() {
        return focus;
    }

    PageField field() {
        return field;
    }

    boolean has(BookUpgrade upgrade) {
        return view().has(upgrade);
    }

    int mapMode() {
        return state.mode == CompendiumViewState.NO_VIEW || has(BookUpgrade.ASSAY_LEDGER) ? state.mode : 0;
    }

    boolean hasNotes() {
        return !data.veins.isEmpty();
    }

    boolean hasClaims() {
        return !view().drills().isEmpty() || !data.claims.isEmpty();
    }

    int number(Loc loc) {
        return pages.number(loc);
    }

    @Override
    protected void init() {
        dirty = true;
        send(new ClaimsRequestPacket(menu.containerId));
    }

    void send(CustomPacketPayload packet) {
        PacketDistributor.sendToServer(packet);
    }

    int containerId() {
        return menu.containerId;
    }

    void refresh() {
        dirty = true;
    }

    void say(String message) {
        toast = message;
        toastUntil = Util.getMillis() + TOAST_MILLIS;
    }

    void focus(Focus next, String value, int max) {
        commit();
        focus = next;
        field = new PageField(value, max);
        dirty = true;
    }

    void commit() {
        Focus was = focus;
        focus = Focus.NONE;
        if (was == Focus.NOTE && state.loc.vein() != null) {
            BookData.Vein vein = data.vein(state.loc.vein());
            if (vein == null || vein.notes().equals(field.value())) return;
            CompoundTag sample = vein.noted();
            sample.putString("notes", field.value());
            send(CompendiumActionPacket.sampleText(menu.containerId, sample.getInt("id"),
                    sample.getString("custom_name"), field.value()));
        } else if (was == Focus.AREA) {
            BookArea area = view().areas().get(state.area);
            if (area == null || field.value().equals(AtlasSpread.name(this, area))) return;
            send(CompendiumActionPacket.renameArea(menu.containerId, area.id(), field.value().strip()));
        }
    }

    void turn(Loc next) {
        openAt = null;
        commit();
        if (next.equals(state.loc)) {
            dirty = true;
            return;
        }
        turnForward = pages.number(next) >= pages.number(state.loc);
        state.loc = next;
        confirmTear = false;
        undo = null;
        map.leave();
        Sheet spare = previous;
        previous = content;
        content = spare;
        dirty = true;
        turnStart = Util.getMillis();
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1f));
    }

    void flip(int by) {
        List<Loc> spreads = pages.spreads();
        int next = spreads.indexOf(state.loc) + by;
        if (next >= 0 && next < spreads.size()) turn(spreads.get(next));
    }

    void openClaim(BookKey key) {
        state.claim = key;
        state.group = 0;
        state.query = "";
        int at = Math.max(0, List.copyOf(data.claims.keySet()).indexOf(key));
        turn(Loc.of(Loc.Kind.CLAIMS, at / Pages.CLAIM_ROWS));
    }

    private void settle() {
        if (openAt != null && data.claims.containsKey(openAt)) {
            openClaim(openAt);
            turnStart = 0;
        }
        if (openAt != null || view().revision() == 0) return;
        Loc loc = state.loc;
        List<Loc> spreads = pages.spreads();
        if (spreads.contains(loc)) return;
        Loc fallback = spreads.getFirst();
        for (Loc spread : spreads) {
            if (spread.chapter() == loc.chapter()) {
                fallback = spread;
                if (spread.kind() == loc.kind() && spread.index() >= loc.index()) break;
            }
        }
        state.loc = fallback;
    }

    private void layout() {
        dirty = false;
        settle();
        fit();
        chrome.clear();
        content.clear();
        Chrome.under(chrome, this);
        switch (state.loc.kind()) {
            case INDEX -> IndexSpread.build(content, this);
            case NOTES -> NotesSpread.build(content, this);
            case VEIN -> VeinSpread.build(content, this);
            case ATLAS -> AtlasSpread.build(content, this);
            case MAP -> MapSpread.build(content, this);
            case CLAIMS -> ClaimsSpread.build(content, this);
        }
        Chrome.feet(content, this);
    }

    private void fit() {
        float fit = Math.min(width / (float) BOOK_WIDTH, height / (float) BOOK_HEIGHT);
        scale = state.fullscreen && state.loc.kind() == Loc.Kind.MAP ? fit : Math.min(1f, fit);
        left = (int) ((width - BOOK_WIDTH * scale) / 2);
        top = (int) ((height - BOOK_HEIGHT * scale) / 2);
    }

    int bookX(double screenX) {
        return (int) Math.floor((screenX - left) / scale) - ORIGIN_X;
    }

    int bookY(double screenY) {
        return (int) Math.floor((screenY - top) / scale);
    }

    void clip(GuiGraphics g, int x, int y, int w, int h) {
        g.enableScissor(Math.round(left + (x + ORIGIN_X) * scale), Math.round(top + y * scale),
                Math.round(left + (x + w + ORIGIN_X) * scale), Math.round(top + (y + h) * scale));
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g, mouseX, mouseY, partialTick);
        if (view().revision() != revision) {
            revision = view().revision();
            data.rebuild(view());
            dirty = true;
        }
        if (dirty) layout();
        int mx = bookX(mouseX);
        int my = bookY(mouseY);
        g.pose().pushPose();
        g.pose().translate(left, top, 0);
        g.pose().scale(scale, scale, 1);
        g.pose().translate(ORIGIN_X, 0, 0);
        String tip = chrome.render(g, mx, my);
        float turned = (Util.getMillis() - turnStart) / (float) TURN_MILLIS;
        if (turned < 1) {
            renderTurn(g, turned);
        } else {
            String inner = content.render(g, mx, my);
            if (inner != null) tip = inner;
        }
        g.pose().translate(0, 0, 500);
        if (Util.getMillis() < toastUntil) renderToast(g);
        if (tip != null) renderTip(g, tip, mx, my);
        g.pose().popPose();
    }

    private void renderTurn(GuiGraphics g, float turned) {
        half(g, turnForward ? previous : content, false);
        half(g, turnForward ? content : previous, true);
        boolean first = turned < 0.5f;
        float open = first ? 1 - turned * 2 : turned * 2 - 1;
        boolean rightSide = turnForward == first;
        int span = Math.round(PAGE_WIDTH * open);
        if (span <= 0) return;
        g.pose().pushPose();
        g.pose().translate(GUTTER, 0, 300);
        g.pose().scale(open, 1, 1);
        g.pose().translate(-GUTTER, 0, 0);
        clip(g, rightSide ? GUTTER : GUTTER - span, PAGE_TOP, span, PAGE_HEIGHT);
        g.blit(Art.PAGES.texture(), rightSide ? GUTTER : GUTTER - PAGE_WIDTH, PAGE_TOP,
                rightSide ? PAGE_WIDTH : 0, 0, PAGE_WIDTH, PAGE_HEIGHT, Art.PAGES.w(), Art.PAGES.h());
        (first ? previous : content).render(g, -1000, -1000);
        g.disableScissor();
        g.pose().popPose();
        int edge = rightSide ? GUTTER + span : GUTTER - span;
        g.pose().pushPose();
        g.pose().translate(0, 0, 450);
        g.fill(edge - 1, PAGE_TOP, edge + 1, PAGE_TOP + PAGE_HEIGHT, 0xFFB79C62);
        g.pose().popPose();
    }

    private void half(GuiGraphics g, Sheet sheet, boolean rightSide) {
        clip(g, rightSide ? GUTTER : -ORIGIN_X, 0, rightSide ? BOOK_WIDTH - GUTTER - ORIGIN_X : GUTTER + ORIGIN_X,
                BOOK_HEIGHT);
        sheet.render(g, -1000, -1000);
        g.disableScissor();
    }

    private void renderToast(GuiGraphics g) {
        int w = font.width(toast) + 12;
        int x = (334 - w) / 2;
        Sheet.stitched(g, x, 175, w, 17);
        g.drawString(font, toast, x + 6, 180, Sheet.INK, false);
    }

    private void renderTip(GuiGraphics g, String tip, int mx, int my) {
        var lines = font.split(Component.literal(tip), TIP_WIDTH);
        int w = 0;
        for (var line : lines) w = Math.max(w, font.width(line));
        int bw = w + TIP_PAD * 2;
        int bh = lines.size() * 10 + 8;
        int x = Math.clamp(mx + 9, -ORIGIN_X, BOOK_WIDTH - ORIGIN_X - bw);
        int y = Math.clamp(my - 14, 0, BOOK_HEIGHT - bh);
        Sheet.stitched(g, x, y, bw, bh);
        for (int i = 0; i < lines.size(); i++) {
            g.drawString(font, lines.get(i), x + TIP_PAD, y + TIP_PAD + i * 10, Sheet.INK, false);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0 || Util.getMillis() - turnStart < TURN_MILLIS) return false;
        commit();
        dirty = true;
        int mx = bookX(mouseX);
        int my = bookY(mouseY);
        if (content.click(mx, my) || chrome.click(mx, my)) return true;
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        return button == 0 && map.drag(dragX / scale, dragY / scale);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0 && map.release(bookX(mouseX), bookY(mouseY))) dirty = true;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (scrollY == 0) return false;
        if (map.wheel(bookX(mouseX), bookY(mouseY), scrollY > 0)) return true;
        flip(scrollY > 0 ? -1 : 1);
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        if (focus != Focus.NONE) {
            if (key == GLFW.GLFW_KEY_ESCAPE || key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
                commit();
            } else {
                field.key(key);
                typed();
            }
            dirty = true;
            return true;
        }
        if (key == GLFW.GLFW_KEY_LEFT || key == GLFW.GLFW_KEY_RIGHT) {
            flip(key == GLFW.GLFW_KEY_LEFT ? -1 : 1);
            return true;
        }
        return super.keyPressed(key, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char typed, int modifiers) {
        if (focus == Focus.NONE) return false;
        field.type(Character.toString(typed));
        typed();
        return true;
    }

    private void typed() {
        dirty = true;
        if (focus != Focus.FIND || state.query.equals(field.value())) return;
        state.query = field.value();
        state.loc = Loc.of(state.loc.kind() == Loc.Kind.CLAIMS ? Loc.Kind.CLAIMS : Loc.Kind.NOTES, 0);
    }

    @Override
    public void tick() {
        LocalPlayer player = minecraft.player;
        if (player != null && player.containerMenu != menu) {
            minecraft.setScreen(null);
            return;
        }
        ticks++;
        if (ticks % REBUILD_TICKS == 0) {
            map.scanInventory();
            dirty = true;
        }
        if (ticks % CLAIM_TICKS == 0 && state.loc.kind() == Loc.Kind.CLAIMS) {
            send(new ClaimsRequestPacket(menu.containerId));
        }
        map.tick();
    }

    @Override
    public void onClose() {
        commit();
        if (minecraft.player != null) minecraft.player.closeContainer();
    }

    @Override
    public void removed() {
        map.close();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
