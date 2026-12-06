package org.moboxmc.MoBoxGame.DeathSwap.Config;

import org.junit.Test;
import org.moboxmc.MoBoxGame.Lib.Config.YamlConfig;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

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
        Path temp = writeTemp("deathswap-config-",yamlText);
        try {
            YamlConfig config = new YamlConfig(temp);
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
        Path temp = writeTemp("deathswap-invalid-",yamlText);
        try {
            YamlConfig config = new YamlConfig(temp);
            DeathSwapSettings.load(config);
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    @Test
    public void messagesContainCoreKeysAndComments() throws Exception {
        String text = resource("moboxgame/deathswap/messages.yml");
        assertTrue(text.contains("# MoBoxGame-DeathSwap 中文消息文件"));
        Path temp = writeTemp("deathswap-messages-",text);
        try {
            YamlConfig config = new YamlConfig(temp);
            assertEquals("&b[MoBoxGame] &r",config.getString("prefix",""));
            assertTrue(config.contains("swap"));
            assertTrue(config.contains("game"));
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    @Test
    public void pluginDescriptorDeclaresSharedDependencies() throws Exception {
        String text = resource("plugin.yml");
        Path temp = writeTemp("deathswap-plugin-",text);
        try {
            YamlConfig config = new YamlConfig(temp);
            assertEquals("MoBoxGame-DeathSwap",config.getString("name",""));
            assertEquals("org.moboxmc.MoBoxGame.DeathSwap.MoBoxGameDeathSwap",config.getString("main",""));
            assertEquals("26.3",config.getString("api-version",""));
            List<String> depend = config.getStringList("depend");
            assertNotNull(depend);
            assertTrue(depend.contains("MoBoxGame-Lib"));
            List<String> softDepend = config.getStringList("softdepend");
            assertNotNull(softDepend);
            assertTrue(softDepend.contains("MoBoxGame-Level"));
            assertTrue(softDepend.contains("MoBoxGame-VIP"));
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    private Path writeTemp(String prefix,String text) throws Exception {
        Path temp = Files.createTempFile(prefix,".yml");
        Files.write(temp,text.getBytes(StandardCharsets.UTF_8));
        return temp;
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