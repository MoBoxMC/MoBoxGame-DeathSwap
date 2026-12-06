package org.moboxmc.MoBoxGame.DeathSwap.Config;

import org.junit.Test;
import org.moboxmc.MoBoxGame.Lib.Config.YamlConfig;
import org.yaml.snakeyaml.Yaml;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

public class ResourceConfigTest {
    @Test
    public void defaultConfigLoadsWithDocumentedDefaults() throws Exception {
        String yamlText = resource("moboxgame/deathswap/config.yml");
        assertTrue(yamlText.contains("# MoBoxGame-DeathSwap 配置文件"));
        assertTrue(yamlText.contains("config-version: 1"));
        assertTrue(yamlText.contains("server-id: \"deathswap-01\""));
        Path temp = Files.createTempFile("deathswap-config-",".yml");
        Files.write(temp,yamlText.getBytes(StandardCharsets.UTF_8));
        try {
            YamlConfig config = new YamlConfig(temp,new Yaml());
            DeathSwapSettings settings = DeathSwapSettings.load(config);
            assertEquals("deathswap-01",settings.getServerId());
            assertEquals(4,settings.getMinPlayers());
            assertEquals(12,settings.getMaxPlayers());
            assertEquals("world",settings.getWorldName());
            assertTrue(settings.isReturnToLobbyEnabled());
            assertTrue(settings.isRequireMatchIdReconnect());
            assertTrue(settings.isPlayerLeaveGameEnabled());
            assertTrue(settings.isLegacyPlayerLeaveWithoutMatchId());
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    @Test(expected = org.moboxmc.MoBoxGame.Lib.Config.ConfigException.class)
    public void maxPlayersBelowMinimumIsRejected() throws Exception {
        String yamlText = resource("moboxgame/deathswap/config.yml").replace("max-players: 12","max-players: 1");
        Path temp = Files.createTempFile("deathswap-invalid-",".yml");
        Files.write(temp,yamlText.getBytes(StandardCharsets.UTF_8));
        try {
            YamlConfig config = new YamlConfig(temp,new Yaml());
            DeathSwapSettings.load(config);
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    @Test
    public void messagesContainCoreKeysAndComments() throws Exception {
        String text = resource("moboxgame/deathswap/messages.yml");
        assertTrue(text.contains("# MoBoxGame-DeathSwap 中文消息文件"));
        Yaml yaml = new Yaml();
        Object loaded = yaml.load(text);
        assertTrue(loaded instanceof Map);
        Map<?,?> root = (Map<?,?>)loaded;
        assertTrue("&b[MoBoxGame] &r".equals(root.get("prefix")));
        assertNotNull(root.get("swap"));
        assertNotNull(root.get("game"));
    }

    @Test
    public void pluginDescriptorTargetsDeathSwapMainClass() throws Exception {
        String text = resource("plugin.yml");
        Yaml yaml = new Yaml();
        Map<?,?> root = (Map<?,?>)yaml.load(text);
        assertEquals("MoBoxGame-DeathSwap",root.get("name"));
        assertEquals("org.moboxmc.MoBoxGame.DeathSwap.MoBoxGameDeathSwap",root.get("main"));
        assertEquals("26.3",root.get("api-version"));
        List<?> depend = (List<?>)root.get("depend");
        assertNotNull(depend);
        assertTrue(depend.contains("MoBoxGame-Lib"));
        List<?> softDepend = (List<?>)root.get("softdepend");
        assertNotNull(softDepend);
        assertTrue(softDepend.contains("MoBoxGame-Level"));
        assertTrue(softDepend.contains("MoBoxGame-VIP"));
    }

    private String resource(String name) throws Exception {
        InputStream input = getClass().getClassLoader().getResourceAsStream(name);
        assertNotNull(name,input);
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        byte[] buffer = new byte[4096];
        int read;
        while ((read = input.read(buffer)) >= 0) {
            output.write(buffer,0,read);
        }
        input.close();
        return new String(output.toByteArray(),StandardCharsets.UTF_8);
    }
}