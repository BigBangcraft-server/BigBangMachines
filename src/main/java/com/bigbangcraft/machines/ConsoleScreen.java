package com.bigbangcraft.machines;

import java.util.*;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

final class ConsoleScreen extends AbstractContainerScreen<ConsoleMenu> {
  private static final int INK = 0xff0f1b26,
      PANEL = 0xff1e3242,
      EDGE = 0xff405465,
      MINT = 0xff76f4cc,
      AMBER = 0xffffbc71,
      TEXT = 0xfff0f1df,
      MUTE = 0xffa6bac7;

  private record Key(int x, int y, int w, int id) {}

  final List<Key> keys = new ArrayList<>();
  int mx, my;

  ConsoleScreen(ConsoleMenu menu, Inventory inv, Component title) {
    super(menu, inv, title);
    imageWidth = 300;
    imageHeight = 214;
  }

  @Override
  public void render(GuiGraphics g, int x, int y, float f) {
    super.render(g, x, y, f);
    renderTooltip(g, x, y);
    if (menu.kind.processor() && mx >= 12 && mx < 169 && my >= 98 && my < 112) {
      List<Component> tip = new ArrayList<>();
      if (!s(22).isEmpty()) {
        tip.add(Component.literal(s(23) + " × " + item(s(22))));
        for (int i = 25; i + 1 < menu.display.length; i += 2)
          tip.add(Component.literal("• " + s(i) + " × " + item(s(i + 1))));
        if (num(24) > 0) tip.add(Component.literal("• " + s(24) + " mB de água"));
      }
      tip.add(Component.literal("Clique para alternar a receita"));
      g.renderComponentTooltip(font, tip, x, y);
    }
  }

  @Override
  protected void renderLabels(GuiGraphics g, int x, int y) {}

  String s(int i) {
    return menu.display.length > i ? menu.display[i] : "";
  }

  int num(int i) {
    try {
      return Integer.parseInt(s(i));
    } catch (Exception ex) {
      return 0;
    }
  }

  String item(String key) {
    var id = ResourceLocation.tryParse(key);
    if (id == null || !BuiltInRegistries.ITEM.containsKey(id)) return key;
    return BuiltInRegistries.ITEM.get(id).getDescription().getString();
  }

  void txt(GuiGraphics g, String label, int x, int y, int w, int color) {
    g.drawString(font, font.plainSubstrByWidth(label, w), x, y, color, false);
  }

  void btn(GuiGraphics g, int x, int y, int w, int id, String label) {
    keys.add(new Key(x, y, w, id));
    boolean hover = mx >= x && mx < x + w && my >= y && my < y + 14;
    int tint = id == 6 ? AMBER : MINT;
    g.fill(x, y, x + w, y + 14, hover ? tint : EDGE);
    g.fill(x + 1, y + 1, x + w - 1, y + 13, hover ? 0xff244758 : 0xff263e4e);
    String content = font.plainSubstrByWidth(label, w - 5);
    txt(g, content, x + (w - font.width(content)) / 2, y + 3, w - 3, hover ? tint : TEXT);
  }

  void gauge(GuiGraphics g, int x, int y, String label, int a, int cap, int color) {
    txt(g, label + "  " + a + " / " + cap, x, y, 157, TEXT);
    g.fill(x, y + 10, x + 157, y + 14, INK);
    if (cap > 0) g.fill(x, y + 10, x + Math.clamp((int) (157L * a / cap), 0, 157), y + 14, color);
  }

  @Override
  protected void renderBg(GuiGraphics g, float frame, int x, int y) {
    keys.clear();
    mx = x - leftPos;
    my = y - topPos;
    g.pose().pushPose();
    g.pose().translate(leftPos, topPos, 0);
    g.fill(1, 1, 301, 216, 0x88000000);
    g.fill(1, 0, 299, 214, EDGE);
    g.fill(0, 1, 300, 213, EDGE);
    g.fill(2, 2, 298, 212, INK);
    g.fill(3, 3, 297, 24, PANEL);
    g.fill(3, 3, 6, 24, AMBER);
    g.renderItem(new ItemStack(Machines.BLOCKS.get(menu.kind)), 9, 5);
    txt(g, title.getString(), 30, 10, 192, TEXT);
    btn(g, 232, 7, 60, 7, s(2));
    g.fill(7, 28, 176, 117, PANEL);
    g.fill(180, 28, 293, 207, PANEL);
    if (menu.kind == Kind.CONTROLLER) control(g);
    else {
      if (menu.kind.generator()) txt(g, "Geração • " + s(7) + " E / ciclo", 12, 34, 158, AMBER);
      else if (menu.kind == Kind.TANK) gauge(g, 12, 33, "Água", num(5), num(6), 0xff54c3ef);
      else if (menu.kind == Kind.BATTERY) gauge(g, 12, 33, "Energia", num(3), num(4), AMBER);
      else txt(g, "Consumo • " + s(8) + " E / ciclo", 12, 34, 158, AMBER);
      if (num(21) == 1) gauge(g, 12, 50, "Água", num(5), num(6), 0xff54c3ef);
      else if (menu.kind.generator()) txt(g, "Combustível na entrada", 12, 52, 158, MUTE);
      else if (menu.kind.worker()) gauge(g, 12, 50, "Progresso", num(11), num(20), MINT);
      else txt(g, "Rede passiva", 12, 56, 158, MUTE);
      if (menu.kind.worker()) {
        for (int i = 0; i < 7; i++) {
          var slot = menu.slots.get(i);
          g.fill(slot.x - 1, slot.y - 1, slot.x + 17, slot.y + 17, EDGE);
          g.fill(slot.x - 1, slot.y - 1, slot.x + 16, slot.y + 16, INK);
        }
        txt(g, "➜", 88, 78, 14, MINT);
        txt(g, "+", 142, 78, 10, AMBER);
        if (menu.kind.processor()) btn(g, 12, 98, 157, 8, "Receita • " + item(s(12)));
        else
          txt(
              g,
              menu.kind.generator() ? "Reserva • " + s(9) + " E" : "Ciclo • " + s(11) + " ticks",
              12,
              100,
              158,
              TEXT);
      }
    }
    for (int i = 7; i < 43; i++) {
      var slot = menu.slots.get(i);
      g.fill(slot.x - 1, slot.y - 1, slot.x + 17, slot.y + 17, EDGE);
      g.fill(slot.x - 1, slot.y - 1, slot.x + 16, slot.y + 16, PANEL);
    }
    txt(g, s(0), 185, 34, 105, AMBER);
    if (menu.kind.worker()) {
      txt(g, s(1), 185, 49, 105, TEXT);
      txt(g, s(10).isEmpty() ? s(13) : "Produção +" + s(10) + "%", 185, 62, 105, MINT);
      g.fill(185, 75, 288, 76, EDGE);
      txt(g, "Equipe", 185, 81, 100, MUTE);
      for (int i = 0; i < 6; i++) {
        String value = s(14 + i);
        if (value.startsWith("+") && s(10).isEmpty())
          btn(g, 185, 93 + i * 16, 103, i, value.substring(1));
        else txt(g, value.length() > 1 ? value.substring(1) : value, 190, 96 + i * 16, 96, MUTE);
      }
      if (!s(10).isEmpty()) btn(g, 185, 190, 103, 6, "Devolver ao PC");
      else txt(g, "Selecione acima", 185, 192, 105, MUTE);
    } else txt(g, "Armazenamento", 185, 51, 104, MUTE);
    g.pose().popPose();
  }

  void control(GuiGraphics g) {
    int page = num(20);
    btn(g, 11, 31, 15, 9, "<");
    btn(g, 154, 31, 15, 10, ">");
    btn(
        g,
        29,
        31,
        122,
        11,
        List.of("Rede", "Estoque", "Histórico").get(page) + "  " + (page + 1) + "/3");
    if (page == 0) {
      txt(g, s(27) + " • " + s(28), 11, 49, 160, MINT);
      txt(g, s(29) + " • " + s(30), 11, 60, 158, TEXT);
      btn(g, 11, 72, 49, 14, s(32));
      btn(g, 62, 72, 49, 13, "Peso " + s(31));
      btn(g, 113, 72, 56, 15, "Localizar");
      btn(g, 11, 88, 79, 12, s(21));
      txt(g, s(24), 95, 91, 73, MINT);
      txt(g, "G / C / déficit  " + s(22), 11, 105, 160, TEXT);
    } else if (page == 1) {
      btn(g, 11, 48, 158, 16, s(33).isEmpty() ? "Escolher produto" : item(s(33)));
      btn(g, 11, 65, 101, 17, s(25));
      btn(g, 114, 65, 55, 18, s(37));
      btn(g, 11, 82, 16, 19, "-");
      txt(g, "Mín " + s(34), 29, 85, 46, TEXT);
      btn(g, 75, 82, 15, 20, "+");
      btn(g, 92, 82, 15, 21, "-");
      txt(g, "Máx " + s(35), 110, 85, 44, TEXT);
      btn(g, 155, 82, 14, 22, "+");
      btn(g, 11, 99, 158, 23, "Limpar seleção (" + s(36) + ")");
    } else {
      txt(g, "Itens e energia • saldo bruto", 11, 49, 160, MINT);
      txt(g, "1 h    " + s(38), 11, 62, 160, TEXT);
      txt(g, "        " + s(39), 11, 72, 160, MUTE);
      txt(g, "24 h  " + s(40), 11, 83, 160, TEXT);
      txt(g, "        " + s(41), 11, 93, 160, MUTE);
      txt(g, "Reserva • " + s(23), 11, 105, 160, AMBER);
    }
  }

  @Override
  public boolean mouseClicked(double x, double y, int button) {
    if (button == 0)
      for (Key key : keys)
        if (x >= leftPos + key.x
            && x < leftPos + key.x + key.w
            && y >= topPos + key.y
            && y < topPos + key.y + 14) {
          minecraft.gameMode.handleInventoryButtonClick(menu.containerId, key.id);
          return true;
        }
    return super.mouseClicked(x, y, button);
  }
}
