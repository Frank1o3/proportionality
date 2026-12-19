package frank1o3.statscale.client.gui;

import java.util.List;
import java.util.function.Consumer;

import org.jetbrains.annotations.Nullable;

import com.frank1o3.franklylib.client.gui.FranklyDepthAware;
import com.frank1o3.franklylib.client.gui.FranklyInputPriority;
import com.frank1o3.franklylib.client.gui.style.FranklyUiStyle;
import com.frank1o3.franklylib.client.gui.style.FranklyUiStyles;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.client.multiplayer.PlayerInfo;

/** Z-indexed suggestion popup used by the admin player name field. */
@Environment(EnvType.CLIENT)
public final class PlayerSuggestionList extends AbstractWidget implements FranklyDepthAware {
    private static final int ROW_HEIGHT = 14;
    private static final int POPUP_Z_INDEX = 20;

    private final Consumer<String> onSelect;
    private final @Nullable Identifier style;
    private int zIndex = POPUP_Z_INDEX;
    private List<PlayerInfo> suggestions = List.of();

    public PlayerSuggestionList(int x, int y, int width, @Nullable Identifier style, Consumer<String> onSelect) {
        super(x, y, width, 1, Component.empty());
        this.style = style;
        this.onSelect = onSelect;
        this.visible = false;
        this.active = false;
    }

    public void setSuggestions(List<PlayerInfo> suggestions) {
        this.suggestions = List.copyOf(suggestions);
        setHeight(Math.max(1, this.suggestions.size() * ROW_HEIGHT));
        this.visible = !this.suggestions.isEmpty();
        this.active = this.visible;
    }

    @Override
    public int getZIndex() {
        return zIndex;
    }

    @Override
    public void setZIndex(int zIndex) {
        this.zIndex = Math.max(1, zIndex);
    }

    @Override
    public boolean isMouseOver(double mouseX, double mouseY) {
        return visible && active && super.isMouseOver(mouseX, mouseY);
    }

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor graphics) {
        if (!visible || suggestions.isEmpty()) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        double mouseX = minecraft.mouseHandler.getScaledXPos(minecraft.getWindow());
        double mouseY = minecraft.mouseHandler.getScaledYPos(minecraft.getWindow());
        boolean hovered = FranklyInputPriority.isHovered(this, isHovered());
        FranklyUiStyles.ComponentState state = FranklyUiStyles.ComponentState.interactionState(
                active, hovered, isFocused());
        FranklyUiStyle uiStyle = FranklyUiStyles.resolveComponent(style, "suggestion_list", null, state,
                FranklyUiStyle.DEFAULT);
        graphics.enableScissor(getX(), getY(), getRight(), getBottom());
        for (int i = 0; i < suggestions.size(); i++) {
            int rowY = getY() + i * ROW_HEIGHT;
            boolean rowHovered = hovered && mouseX >= getX() && mouseX < getRight()
                    && mouseY >= rowY && mouseY < rowY + ROW_HEIGHT;
            graphics.fill(getX(), rowY, getRight(), rowY + ROW_HEIGHT,
                    rowHovered ? uiStyle.hoverBackground() : uiStyle.background());
            if (rowHovered) {
                graphics.fill(getX(), rowY, getX() + 2, rowY + ROW_HEIGHT, uiStyle.accentColor());
            }
            graphics.text(Minecraft.getInstance().font,
                    Component.literal(suggestions.get(i).getProfile().name()),
                    getX() + uiStyle.padding() + 2, rowY + 3, uiStyle.textColor(), false);
        }
        graphics.disableScissor();
    }

    @Override
    public void onClick(MouseButtonEvent event, boolean doubleClick) {
        int index = (int) ((event.y() - getY()) / ROW_HEIGHT);
        if (index >= 0 && index < suggestions.size()) {
            onSelect.accept(suggestions.get(index).getProfile().name());
        }
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        defaultButtonNarrationText(output);
    }
}
