package baphomethlabs.fortytwoedit.gui.screen;

import java.time.Duration;
import java.util.List;
import java.util.function.Supplier;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import com.google.common.collect.Lists;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.ChatFormatting;
import net.minecraft.client.GameNarrator;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ComponentPath;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.ContainerObjectSelectionList;
import net.minecraft.client.gui.components.MultiLineTextWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.navigation.FocusNavigationEvent;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import baphomethlabs.fortytwoedit.BlackMagick;
import baphomethlabs.fortytwoedit.FortytwoEdit;
import baphomethlabs.fortytwoedit.OptionsUtil;
import baphomethlabs.fortytwoedit.gui.TextSuggestor;
import baphomethlabs.fortytwoedit.gui.screen.ItemBuilderScreen.RowWidget;
import baphomethlabs.fortytwoedit.gui.widget.WidgetUtil;

public abstract class GenericScreen extends Screen {

    protected static final Identifier TEXTURE_GENERIC = Identifier.fromNamespaceAndPath("42edit", "textures/gui/generic.png");
    protected static final Identifier TEXTURE_MENU_BAR = Identifier.fromNamespaceAndPath("42edit", "textures/gui/menu_bar.png");
    protected int backgroundWidth = 12 * 20;
    protected int backgroundHeight = 9 * 22;
    protected int x; // to_do rename to leftPos and topPos (see AbstractContainerScreen)
    protected int y;
    protected static final int LABEL_COLOR = 0xFFA0A0A0;
    protected static final int LABEL_COLOR_DIM = 0xFF404040;
    protected static final int ERROR_COLOR = 0xFFFF5555;
    protected static final int TEXT_COLOR = 0xFFFFFFFF;
    public static final int WID_HEIGHT = 20; // standard widget height
    protected static final int WID_SPACE = 4; // standard horizontal spacing between widgets
    protected static final int GUI_SPACE = 5; // standard starting position for widget in top corner of gui (for both x and y)
    protected static final int WID_LEFT = 10; // standard spacing before first widget in row
    protected static final int ROW_HEIGHT = 22; // standard spacing amounts between rows of widgets
    protected static final int ROW_WIDTH = 208;
    protected static final int ROW_WIDTH_HALF_WID = (ROW_WIDTH - WID_SPACE) / 2;
    protected static final int TOP_OFFSET = (ROW_HEIGHT - WID_HEIGHT) / 2;
    protected static final int NARROW_OFFSET = 10;
    protected static final int WID_LEFT_NARROW = WID_LEFT + NARROW_OFFSET;
    protected static final int SCROLL_ROW_LEFT_OFFSET = 3;
    protected static final int MULTI_LINE_TEXT_WIDGET_Y_OFFSET = 6;
    public static final int WID_MIN_WIDTH = 10;
    public static final int WID_WIDTH_FULL = ROW_WIDTH - NARROW_OFFSET;
    public static final int WID_WIDTH_HALF = (WID_WIDTH_FULL - WID_SPACE) / 2;
    public static final Duration TOOLTIP_DELAY = Duration.ofMillis(500L);
    public static final Duration TOOLTIP_DELAY_SHORT = Duration.ofMillis(100L);
    public static final int MAX_TEXT_LENGTH = 131072;
    public static final char UNICODE_SECTION_SIGN_CHAR = '\u00a7';
    public static final String UNICODE_SECTION_SIGN = "" + UNICODE_SECTION_SIGN_CHAR;
    public static final String UNICODE_UP_ARROW = "\u2227";
    public static final String UNICODE_DOWN_ARROW = "\u2228";
    public static final String UNICODE_CHECK = "\u2611";
    public static final String UNICODE_X = "\u2612";
    public static final String UNICODE_REFRESH = "🗘";
    public static final Component ERROR_CREATIVE = Component.empty().append("Creative required").withStyle(ChatFormatting.RED);
    public static final Tooltip TT_CREATIVE = Tooltip.create(ERROR_CREATIVE);

    private static String prevTooltipRaw = null;
    private static String prevTooltipNbt = null;
    private static long prevTooltipTime = 0L;
    private static long prevTooltipCopyTime = 0L;
    private static final int TOOLTIP_COPY_COOLDOWN = 2000;
    private static int prevTooltipScroll = 0;
    private static int prevTooltipLines = -1;

    private boolean unsel = false;
    private boolean hasTitle = false;
    private ItemStack titleItem = null;
    public final WidgetUtil WIDGET_UTIL;
    protected ScrollList SCROLL_PANE = null;
    protected TextSuggestor suggs = null;

    protected void setupScrollPane() {
        setupScrollPane(true, ROW_HEIGHT);
    }

    protected void setupScrollPane(boolean narrow, int rowHeight) {
        SCROLL_PANE = new ScrollList(narrow, rowHeight);
        this.addRenderableWidget(SCROLL_PANE);
    }

    protected void finalizeScrollPane() {
        if (SCROLL_PANE != null && SCROLL_PANE.isScrollable()) {
            SCROLL_PANE.addRow();
        }
    }

    protected ScrollList paneScroll() {
        return SCROLL_PANE;
    }

    public static void setCurrentTooltip(Component text) {
        prevTooltipTime = System.currentTimeMillis();
        String newTooltipNbt = BlackMagick.textComponentToSnbt(text);
        if (prevTooltipNbt == null || !prevTooltipNbt.equals(newTooltipNbt)) {
            prevTooltipNbt = newTooltipNbt;
            prevTooltipRaw = BlackMagick.textComponentToStringLiteral(text);
            prevTooltipScroll = 0;
            prevTooltipLines = -1;
        }
    }
    public static void setCurrentTooltipLines(int lines) {
        prevTooltipLines = lines;
    }
    public static void setCurrentTooltipScroll(int i) {
        prevTooltipScroll = i;
    }
    public static int getCurrentTooltipScroll() {
        return prevTooltipScroll;
    }

    public GenericScreen(String title) {
        this(title == null ? null : Component.nullToEmpty(title));
    }

    public GenericScreen(Component title) {
        this(title, null);
    }

    public GenericScreen(String title, Item item) {
        this(title == null ? null : Component.nullToEmpty(title), item);
    }

    public GenericScreen(Component title, Item item) {
        super(title == null ? GameNarrator.NO_TITLE : title);
        if (title != null)
            hasTitle = true;
        if (item != null)
            titleItem = new ItemStack(item);
        WIDGET_UTIL = createWidgetUtil();
    }

    private WidgetUtil createWidgetUtil() {
        return new WidgetUtil(minecraft, this);
    }

    public boolean shouldCloseOnKeybind() {
        return true;
    }

    protected Identifier getBackgroundTexture() {
        return TEXTURE_GENERIC;
    }

    protected void extractBehindBackgroundTexture(GuiGraphicsExtractor context) {}

    protected void changeScreen(Screen newScreen) {
        this.onCloseAction();
        minecraft.gui.setScreen(newScreen);
    }

    protected void addBackButton() {
        addBackButton(FortytwoEdit.DEFAULT_SCREEN);
    }

    protected void addBackButton(Supplier<GenericScreen> backScreen) {
        this.addRenderableWidget(WIDGET_UTIL.newButton("Back",
            btn -> changeScreen(backScreen.get())).setPosition(x + GUI_SPACE, y + GUI_SPACE).setSize(40).build());
    }

    public static void drawEntity(GuiGraphicsExtractor guiGraphics, int i, int j, int k, int l, int m, float f, float g, float h, LivingEntity livingEntity, boolean flip) {
        try {
            EntityRenderState entityRenderState = extractRenderState(livingEntity);
            drawEntity(guiGraphics, i, j, k, l, m, f, g, h, entityRenderState, flip);
        } catch (Exception ex) {}
    }

    /**
     * Modified from {@link net.minecraft.client.gui.screens.inventory.InventoryScreen#extractEntityInInventoryFollowsMouse}
     * Replace y body rot 180.0F occurances with 0.0F to flip player backwards. Do not replace 180.0 in quaternion
     * Copy referenced `extractRenderState` method here
     */
    private static void drawEntity(GuiGraphicsExtractor guiGraphics, int i, int j, int k, int l, int m, float f, float g, float h, EntityRenderState entityRenderState, boolean flip) {
        float n = (i + k) / 2.0F;
        float o = (j + l) / 2.0F;
        float p = (float)Math.atan((n - g) / 40.0F);
        float q = (float)Math.atan((o - h) / 40.0F);
        Quaternionf quaternionf = new Quaternionf().rotateZ((float) Math.PI);
        Quaternionf quaternionf2 = new Quaternionf().rotateX(q * 20.0F * (float) (Math.PI / 180.0));
        quaternionf.mul(quaternionf2);
        if (entityRenderState instanceof LivingEntityRenderState livingEntityRenderState) {
            livingEntityRenderState.bodyRot = (flip ? 0.0F : 180.0F) + p * 20.0F;
            livingEntityRenderState.yRot = p * 20.0F;
            if (livingEntityRenderState.pose != Pose.FALL_FLYING) {
                livingEntityRenderState.xRot = -q * 20.0F;
            } else {
                livingEntityRenderState.xRot = 0.0F;
            }

            livingEntityRenderState.boundingBoxWidth = livingEntityRenderState.boundingBoxWidth / livingEntityRenderState.scale;
            livingEntityRenderState.boundingBoxHeight = livingEntityRenderState.boundingBoxHeight / livingEntityRenderState.scale;
            livingEntityRenderState.scale = 1.0F;
        }

        Vector3f vector3f = new Vector3f(0.0F, entityRenderState.boundingBoxHeight / 2.0F + f, 0.0F);
        guiGraphics.entity(entityRenderState, m, vector3f, quaternionf, quaternionf2, i, j, k, l);
    }
    private static EntityRenderState extractRenderState(LivingEntity livingEntity) {
        EntityRenderDispatcher entityRenderDispatcher = Minecraft.getInstance().getEntityRenderDispatcher();
        EntityRenderer<? super LivingEntity, ?> entityRenderer = entityRenderDispatcher.getRenderer(livingEntity);
        EntityRenderState entityRenderState = entityRenderer.createRenderState(livingEntity, 1.0F);
        entityRenderState.lightCoords = 15728880;
        entityRenderState.shadowPieces.clear();
        entityRenderState.outlineColor = 0;
        return entityRenderState;
    }

    @Override
    protected void init() {
        super.init();
        x = (this.width - this.backgroundWidth) / 2;
        y = (this.height - this.backgroundHeight) / 2;
        FortytwoEdit.quickScreen = FortytwoEdit.DEFAULT_SCREEN;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor context) {
        this.extractTransparentBackground(context);
        this.extractBehindBackgroundTexture(context);

        Identifier backgroundTexture = getBackgroundTexture();
        if (backgroundTexture != null)
            context.blit(GuiPipeline.TEXTURED, backgroundTexture, this.x, this.y, 0.0F, 0.0F, this.backgroundWidth, this.backgroundHeight, 256, 256);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent mouseButtonEvent, boolean doubleTap) {
        if (super.mouseClicked(mouseButtonEvent, doubleTap))
            return true;
        unsel();
        return false;
    }

    @Override
    public boolean keyPressed(KeyEvent keyEvent) {
        if (suggs == null && System.currentTimeMillis() - prevTooltipTime < 100) {
            if (keyEvent.hasControlDown() && keyEvent.key() == InputConstants.KEY_C) {
                if (prevTooltipNbt != null) {
                    if (keyEvent.hasAltDown()) {
                        if (System.currentTimeMillis() - prevTooltipCopyTime > TOOLTIP_COPY_COOLDOWN || !prevTooltipNbt.equals(FortytwoEdit.getClipboard())) {
                            FortytwoEdit.setClipboard(prevTooltipNbt);
                            FortytwoEdit.showToast("Clipboard", "Tooltip component copied");
                            prevTooltipCopyTime = System.currentTimeMillis();
                        }
                    }
                    else {
                        if (System.currentTimeMillis() - prevTooltipCopyTime > TOOLTIP_COPY_COOLDOWN || !prevTooltipRaw.equals(FortytwoEdit.getClipboard())) {
                            FortytwoEdit.setClipboard(prevTooltipRaw);
                            FortytwoEdit.showToast("Clipboard", "Tooltip text copied");
                            prevTooltipCopyTime = System.currentTimeMillis();
                        }
                    }
                }
                return true;
            }
            if (keyEvent.hasControlDown() && (keyEvent.key() == InputConstants.KEY_PAGEUP || keyEvent.key() == InputConstants.KEY_PAGEDOWN)) {
                int cycleCount = 1;
                if (keyEvent.hasAltDown() && prevTooltipLines > 0)
                    cycleCount = prevTooltipLines;
                if (keyEvent.key() == InputConstants.KEY_PAGEUP)
                    cycleCount *= -1;

                if (cycleCount > 0 && Integer.MAX_VALUE - prevTooltipScroll < cycleCount)
                    prevTooltipScroll = Integer.MAX_VALUE;
                else {
                    prevTooltipScroll += cycleCount;
                    if (prevTooltipScroll < 0)
                        prevTooltipScroll = 0;
                }

                return true;
            }
            if (keyEvent.hasControlDown() && keyEvent.key() == InputConstants.KEY_HOME) {
                if (prevTooltipScroll != 0) {
                    prevTooltipScroll = 0;
                }
                return true;
            }
            if (keyEvent.hasControlDown() && keyEvent.key() == InputConstants.KEY_END) {
                if (prevTooltipScroll != Integer.MAX_VALUE) {
                    prevTooltipScroll = Integer.MAX_VALUE;
                }
                return true;
            }
        }
        if (super.keyPressed(keyEvent)) {
            return true;
        }
        if (OptionsUtil.Keybinds.KEY_OPEN_MAGICK_GUI.matches(keyEvent) || minecraft.options.keyInventory.matches(keyEvent)) {
            if (shouldCloseOnKeybind()) {
                this.onClose();
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    public void unsel() {
        unsel = true;
    }

    public void focusWidget(AbstractWidget w) {
        ComponentPath path = ComponentPath.path(this, w.nextFocusPath(new FocusNavigationEvent.InitialFocus()));
        if (path != null) {
            this.changeFocus(path);
        }
    }

    @Override
    public void rebuildWidgets() {
        double scroll = 0;
        if (SCROLL_PANE != null)
            scroll = SCROLL_PANE.scrollAmount();
        super.rebuildWidgets();
        if (SCROLL_PANE != null)
            SCROLL_PANE.setScrollAmount(scroll);
    }

    protected void onCloseAction() {}

    @Override
    public void onClose() {
        onCloseAction();
        super.onClose();
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor context) {
        super.extractRenderState(context);
        if (hasTitle) {
            context.centeredText(this.font, this.getTitle(), this.width / 2, y + 11, TEXT_COLOR);
            if (titleItem != null)
                context.fakeItem(titleItem, (this.width - this.font.width(this.getTitle())) / 2 - 20, y + 7);
        }
    }

    @Override
    public void tick() {
        if (unsel) {
            clearFocus();
            unsel = false;
        }

        super.tick();
    }

    ///////////////////////////////////////////////////////////////////////////////////////////////

    /**
     * Modified from {@link net.minecraft.client.gui.screens.worldselection.EditGameRulesScreen.RuleList}
     */
    protected class ScrollList extends ContainerObjectSelectionList<ScrollRow> {

        public static final int AREA_WIDTH_OFFSET = -30;
        public static final int AREA_HEIGHT_OFFSET = -32 - 5;
        public static final int AREA_Y_OFFSET = 32;
        public static final int AREA_Y_OFFSET_NARROW = 9;

        public final boolean NARROW;

        public ScrollList(boolean narrow, int rowHeight) {
            super(GenericScreen.this.minecraft,
                GenericScreen.this.width + AREA_WIDTH_OFFSET,
                GenericScreen.this.backgroundHeight + AREA_HEIGHT_OFFSET - (narrow ? AREA_Y_OFFSET_NARROW : 0),
                GenericScreen.this.y + AREA_Y_OFFSET + (narrow ? AREA_Y_OFFSET_NARROW : 0),
                rowHeight);
            NARROW = narrow;
        }

        public ScrollRow addRow() {
            this.addEntry(new ScrollRow(NARROW));
            return getRow();
        }

        public ScrollRow addRow(ScrollRow row) {
            this.addEntry(row);
            return getRow();
        }

        public ScrollRow addRowPrepend() {
            this.addEntryToTop(new ScrollRow(NARROW));
            return this.children().getFirst();
        }

        public ScrollRow addRow(PosWidget... posWidgets) {
            ScrollRow row = new ScrollRow(NARROW);
            for (PosWidget pw : posWidgets) {
                row.add(pw);
            }
            return addRow(row);
        }

        public ScrollRow addRow(AbstractWidget... widgets) {
            ScrollRow row = new ScrollRow(NARROW);
            for (AbstractWidget w : widgets) {
                row.add(w);
            }
            return addRow(row);
        }

        public ScrollRow addRow(String title) {
            return addRow(title, true);
        }

        public ScrollRow addRow(String title, boolean centered) {
            return addRow(Component.nullToEmpty(title), centered);
        }

        public ScrollRow addRow(Component title) {
            return addRow(title, true);
        }

        public ScrollRow addRow(Component title, boolean centered) {
            ScrollRow row = new ScrollRow(NARROW);
            row.add(new MultiLineTextWidget(Component.empty().withColor(LABEL_COLOR).append(title), GenericScreen.this.font), true, MULTI_LINE_TEXT_WIDGET_Y_OFFSET);
            if (centered)
                row.center();
            return addRow(row);
        }

        public ScrollRow getRow() {
            if (this.children().isEmpty())
                this.addRow();
            return this.children().getLast();
        }

        public void centerAll() {
            for (ScrollRow row : this.children()) {
                row.center();
            }
        }

        public int getSize() {
            return this.children().size();
        }

        public boolean isEmpty() {
            return this.children().isEmpty();
        }

        public boolean isScrollable() {
            return this.scrollable();
        }

        @Override
        protected void extractListSeparators(GuiGraphicsExtractor context) {}

        @Override
        protected void extractListBackground(GuiGraphicsExtractor context) {}

        @Override
        public boolean mouseClicked(MouseButtonEvent mouseButtonEvent, boolean doubleTap) {
            if (super.mouseClicked(mouseButtonEvent, doubleTap))
                return true;
            unsel();
            return false;
        }

    }

    /**
     * Modified from {@link net.minecraft.client.gui.screens.worldselection.EditGameRulesScreen.RuleEntry}
     */
    protected class ScrollRow extends ContainerObjectSelectionList.Entry<ScrollRow> {

        protected final List<PosWidget> children = Lists.newArrayList();
        protected final List<AbstractWidget> childrenCache = Lists.newArrayList();
        protected final int LEFT_START;

        public ScrollRow(boolean narrow) {
            this.LEFT_START = (narrow ? WID_LEFT_NARROW : WID_LEFT) + SCROLL_ROW_LEFT_OFFSET;
        }

        private ScrollRow set(int i, PosWidget posWidget) {
            childrenCache.clear();
            if (i == -1)
                children.add(posWidget);
            else
                children.set(i, posWidget);
            return this;
        }

        public ScrollRow add(PosWidget posWidget) {
            return set(-1, posWidget);
        }

        public ScrollRow add(AbstractWidget w, int x, int y) {
            return add(new PosWidget(w, x, y));
        }

        private ScrollRow add(AbstractWidget w, boolean padLeft, int y) {
            return add(w, children.isEmpty() ? LEFT_START : (getRight() + (padLeft ? WID_SPACE : 0)), y);
        }

        public ScrollRow add(AbstractWidget w, int y) {
            return add(w, true, y);
        }

        public ScrollRow add(AbstractWidget w) {
            return add(w, 0);
        }

        public ScrollRow addNoPad(AbstractWidget w, int y) {
            return add(w, false, y);
        }

        public ScrollRow addNoPad(AbstractWidget w) {
            return addNoPad(w, 0);
        }

        public ScrollRow center() {
            int left = getLeft();
            int right = getRight();
            int offset = ((backgroundWidth - (right - left)) / 2) + SCROLL_ROW_LEFT_OFFSET - left;
            return shiftRight(offset);
        }

        public ScrollRow shiftRight(int offset) {
            for (int i = 0; i < children.size(); i++) {
                set(i, PosWidget.create(children.get(i).w(), children.get(i).x() + offset, children.get(i).y()));
            }
            return this;
        }

        public ScrollRow stretchPrev() {
            return stretchPrev(1);
        }

        public ScrollRow stretchPrev(int prev) {
            if (!children.isEmpty() && prev > 0 && children.size() - prev >= 0) {
                int offset = WID_WIDTH_FULL - (getRight() - getLeft());
                AbstractWidget w = children.get(children.size() - prev).w();
                int newWidth = w.getWidth() + offset;
                int realNewWidth = Math.max(newWidth, WID_MIN_WIDTH);
                w.setSize(realNewWidth, w.getHeight());
                if (prev > 1)
                    for (int i = children.size() - prev + 1; i < children.size(); i++)
                        set(i, PosWidget.create(children.get(i).w(), children.get(i).x() + offset + (realNewWidth - newWidth), children.get(i).y()));
            }
            return this;
        }

        public int getLeft() {
            int temp = 0;
            if (!this.children.isEmpty())
                temp = this.children.get(0).x();
            for (PosWidget pw : this.children)
                if (pw.x() < temp)
                    temp = pw.x();
            return temp;
        }

        public int getRight() {
            int temp = 0;
            if (!this.children.isEmpty())
                temp = this.children.get(0).x() + this.children.get(0).w().getWidth();
            for (PosWidget pw : this.children) {
                int thisRight = pw.x() + pw.w().getWidth();
                if (thisRight > temp)
                    temp = thisRight;
            }
            return temp;
        }

        private List<AbstractWidget> getChildrenCache() {
            if (childrenCache.isEmpty()) {
                for (PosWidget pw : this.children)
                    childrenCache.add(pw.w());
            }
            return this.childrenCache;
        }

        @Override
        public List<? extends GuiEventListener> children() {
            return getChildrenCache();
        }

        @Override
        public List<? extends NarratableEntry> narratables() {
            return getChildrenCache();
        }

        @Override
        public boolean mouseClicked(MouseButtonEvent mouseButtonEvent, boolean doubleTap) {
            if (super.mouseClicked(mouseButtonEvent, doubleTap))
                return true;
            unsel();
            return false;
        }

        @Override
        public void extractContent(GuiGraphicsExtractor context, boolean hovered) {
            for (PosWidget posWidget : this.children) {
                posWidget.repositionInRow(this);
                posWidget.w().extractRenderState(context);
            }
        }

    }

    protected static record PosWidget(AbstractWidget w, int x, int y) {

        public static PosWidget create(AbstractWidget w, int x, int y) {
            return new PosWidget(w, x, y);
        }

        public static PosWidget create(AbstractWidget w, int x) {
            return create(w, x, 0);
        }

        public static PosWidget create(AbstractWidget w) {
            return create(w, 0, 0);
        }

        public void repositionInScreen(GenericScreen screen) {
            w.setPosition(screen.x + x, screen.y + y);
        }

        public void repositionInRow(ScrollRow row) {
            w.setPosition(row.getContentX() + x, row.getContentY() + y);
        }

        public void repositionInRow(RowWidget row) {
            w.setPosition(row.getContentX() + x, row.getContentY() + y);
        }

    }

}
