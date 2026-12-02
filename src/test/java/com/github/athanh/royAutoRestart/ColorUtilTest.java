package com.github.athanh.royAutoRestart;

import com.github.athanh.royAutoRestart.utils.ColorUtil;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class ColorUtilTest {

    @Test
    public void testLegacyColorFormatting() {
        String input = "&cRed &aGreen &lBold &rReset";
        String output = ColorUtil.colorize(input);
        assertTrue(output.contains("§cRed"));
        assertTrue(output.contains("§aGreen"));
        assertTrue(output.contains("§lBold"));
        assertTrue(output.contains("Reset"));
        assertEquals("Red Green Bold Reset", ColorUtil.stripColor(input));
    }

    @Test
    public void testHexColorFormatting() {
        String input = "&#FF5556Red Text &#00AA01Green &x&1&1&2&2&3&3SpigotHex";
        String output = ColorUtil.colorize(input);
        assertTrue(output.contains("§x§f§f§5§5§5§6Red Text"));
        assertTrue(output.contains("§x§0§0§a§a§0§1Green"));
        assertTrue(output.contains("§x§1§1§2§2§3§3SpigotHex"));
    }

    @Test
    public void testTwoStopGradient() {
        String input = "<gradient:#FF0000:#00FF00>Hello World</gradient>";
        String output = ColorUtil.colorize(input);
        assertFalse(output.contains("<gradient"));
        assertFalse(output.contains("</gradient>"));
        assertTrue(output.contains("§x§f§f§0§0§0§0H"));
        assertTrue(output.contains("§x§0§0§f§f§0§0d"));
    }

    @Test
    public void testMultiStopGradientWithFormatting() {
        String input = "<gradient:#aaaaaa:#bbbbbb:#cccccc:#N>&lSERVER RESTART</gradient>";
        String output = ColorUtil.colorize(input);
        assertFalse(output.contains("<gradient"));
        assertFalse(output.contains("</gradient>"));
        assertTrue(output.contains("§lS"));
        assertEquals("SERVER RESTART", ColorUtil.stripColor(input));
    }

    @Test
    public void testRainbowFormatting() {
        String input = "<rainbow>Rainbow Text</rainbow>";
        String output = ColorUtil.colorize(input);
        assertFalse(output.contains("<rainbow>"));
        assertFalse(output.contains("</rainbow>"));
        assertTrue(output.contains("§x"));
        assertTrue(output.contains("R"));
    }

    @Test
    public void testMixedMiniMessageHexAndLegacy() {
        String input = "<gradient:#FF416C:#8A2387>&lSERVER</gradient> &#2ecc71Online &cAlert <bold>Now</bold>";
        String output = ColorUtil.colorize(input);
        assertFalse(output.contains("<gradient"));
        assertFalse(output.contains("<bold>"));
        assertTrue(output.contains("§lS"));
        assertTrue(output.contains("§x§2§e§c§c§7§1Online"));
        assertTrue(output.contains("§cAlert"));
        assertTrue(output.contains("§lNow"));
        assertEquals("SERVER Online Alert Now", ColorUtil.stripColor(input));
    }

    @Test
    public void testClickEventPreservesUrl() {
        String url = "https://www.spigotmc.org/resources/royautorestart.124361/?a=1&b=2";
        String input = "&#f39c12New update! <click:open_url:'" + url + "'>&#55ffff&n[Download]</click>";
        Component component = ColorUtil.toComponent(input);

        assertEquals("New update! [Download]", PlainTextComponentSerializer.plainText().serialize(component));
        ClickEvent clickEvent = findClickEvent(component);
        assertNotNull(clickEvent, "Expected a ClickEvent on the parsed Component");
        assertEquals(ClickEvent.Action.OPEN_URL, clickEvent.action());
        assertEquals(url, clickEvent.value());
    }

    @Test
    public void testToComponentNullAndEmpty() {
        assertEquals(Component.empty(), ColorUtil.toComponent(null));
        assertEquals(Component.empty(), ColorUtil.toComponent(""));
        assertEquals("", ColorUtil.colorize(null));
        assertEquals("", ColorUtil.colorize(""));
    }

    @Test
    public void testStripColor() {
        String input = "<gradient:#FF0000:#00FF00>&lHello &cWorld</gradient> &#FFAA00Test <click:open_url:'https://example.com'>Link</click>";
        String stripped = ColorUtil.stripColor(input);
        assertEquals("Hello World Test Link", stripped);
    }

    private ClickEvent findClickEvent(Component component) {
        if (component.clickEvent() != null) {
            return component.clickEvent();
        }
        for (Component child : component.children()) {
            ClickEvent found = findClickEvent(child);
            if (found != null) {
                return found;
            }
        }
        return null;
    }
}
