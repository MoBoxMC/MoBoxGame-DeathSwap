package org.moboxmc.MoBoxGame.DeathSwap;

import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;
import org.moboxmc.MoBoxGame.DeathSwap.Command.DeathSwapCommand;
import org.moboxmc.MoBoxGame.DeathSwap.Config.DeathSwapSettings;
import org.moboxmc.MoBoxGame.DeathSwap.Game.GameManager;
import org.moboxmc.MoBoxGame.DeathSwap.Integration.GameMessageHandler;
import org.moboxmc.MoBoxGame.DeathSwap.Integration.LevelPointService;
import org.moboxmc.MoBoxGame.DeathSwap.Integration.ProxyBridge;
import org.moboxmc.MoBoxGame.DeathSwap.Integration.VipMultiplierService;
import org.moboxmc.MoBoxGame.DeathSwap.Listener.GameListener;
import org.moboxmc.MoBoxGame.DeathSwap.Motd.MotdService;
import org.moboxmc.MoBoxGame.DeathSwap.World.WorldController;
import org.moboxmc.MoBoxGame.Lib.API.LibApi;
import org.moboxmc.MoBoxGame.Lib.Config.ConfigException;
import org.moboxmc.MoBoxGame.Lib.Config.YamlConfigService;
import org.moboxmc.MoBoxGame.Lib.Message.MessageService;
import org.moboxmc.MoBoxGame.Lib.Message.YamlMessageService;
import org.moboxmc.MoBoxGame.Lib.Protocol.MessageType;
import org.moboxmc.MoBoxGame.Lib.Spigot.SpigotPlatformAdapter;

import java.util.logging.Level;

/**
 * MoBoxGame-DeathSwap 插件入口。
 */
public final class MoBoxGameDeathSwap extends JavaPlugin {
    private static final String CONFIG_RESOURCE = "moboxgame/deathswap/config.yml";
    private static final String MESSAGES_RESOURCE = "moboxgame/deathswap/messages.yml";

    private YamlConfigService configService;
    private MessageService messages;
    private SpigotPlatformAdapter platform;
    private LibApi lib;
    private DeathSwapSettings settings;
    private WorldController worldController;
    private MotdService motdService;
    private GameManager gameManager;

    @Override
    public void onEnable() {
        try {
            configService = new YamlConfigService(getDataFolder().toPath(),CONFIG_RESOURCE,MESSAGES_RESOURCE);
            settings = DeathSwapSettings.load(configService.getConfig());
            messages = new YamlMessageService(configService.getMessages());
            platform = new SpigotPlatformAdapter(this,settings.getServerId());
            platform.getLogger().setDebug(configService.getConfig().getBoolean("debug",false));

            lib = Bukkit.getServicesManager().load(LibApi.class);
            if (lib == null || !lib.isStarted()) {
                throw new IllegalStateException("MoBoxGame-Lib 共享插件未提供已启动的 LibApi");
            }

            World world = getServer().getWorld(settings.getWorldName());
            if (world == null) {
                throw new ConfigException("找不到游戏世界：" + settings.getWorldName());
            }
            worldController = new WorldController(world,platform.getLogger(),settings);
            ProxyBridge proxyBridge = new ProxyBridge(lib,platform.getLogger());
            LevelPointService levelPointService = new LevelPointService(this,platform.getLogger());
            VipMultiplierService vipMultiplierService = new VipMultiplierService(this,platform.getLogger());
            motdService = new MotdService(lib.getMotdCodec(),messages,platform.getLogger(),settings,lib);
            gameManager = new GameManager(messages,platform.getScheduler(),platform.getLogger(),
                    worldController,motdService,proxyBridge,levelPointService,vipMultiplierService,settings);

            GameMessageHandler messageHandler = new GameMessageHandler(gameManager,lib.getPayloadCodec(),platform.getLogger());
            lib.getMessageBus().register(MessageType.PLAYER_CONNECT,messageHandler);
            lib.getMessageBus().register(MessageType.PLAYER_LEAVE_GAME,messageHandler);

            DeathSwapCommand command = new DeathSwapCommand(this,gameManager,messages);
            PluginCommand pluginCommand = getCommand("mobogame-deathswap");
            if (pluginCommand == null) {
                throw new IllegalStateException("plugin.yml 缺少 mobogame-deathswap 命令");
            }
            pluginCommand.setExecutor(command);
            pluginCommand.setTabCompleter(command);
            getServer().getPluginManager().registerEvents(new GameListener(gameManager,messages),this);
            gameManager.start();
            platform.getLogger().info("MoBoxGame-DeathSwap 已启用，共享 Lib " + lib.getVersion()
                    + "，协议 " + lib.getProtocolVersion());
        } catch (Throwable throwable) {
            if (platform != null) {
                platform.getLogger().error("MoBoxGame-DeathSwap 初始化失败",throwable);
            } else {
                getLogger().log(Level.SEVERE,"MoBoxGame-DeathSwap 初始化失败",throwable);
            }
            getServer().getPluginManager().disablePlugin(this);
        }
    }

    @Override
    public void onDisable() {
        if (gameManager != null) {
            gameManager.shutdown();
        }
        if (platform != null) {
            platform.getScheduler().cancelAll();
        }
    }

    /**
     * 管理员热重载。只重载 DeathSwap 自己的配置与消息，不停止或重载共享 Lib。
     */
    public boolean reloadPluginConfig() {
        if (gameManager == null || !gameManager.canReload()) {
            return false;
        }
        try {
            configService.reload();
            messages.reload();
            DeathSwapSettings loaded = DeathSwapSettings.load(configService.getConfig());
            if (!settings.getWorldName().equalsIgnoreCase(loaded.getWorldName())) {
                platform.getLogger().warn("arena.world 不能热切换，请重启服务器后生效");
                return false;
            }
            settings = loaded;
            platform.getLogger().setDebug(configService.getConfig().getBoolean("debug",false));
            worldController.setSettings(settings);
            motdService.setSettings(settings);
            gameManager.setSettings(settings);
            gameManager.reloadWaiting();
            platform.getLogger().info("MoBoxGame-DeathSwap 配置已重新加载");
            return true;
        } catch (Exception exception) {
            platform.getLogger().error("MoBoxGame-DeathSwap 重载配置失败",exception);
            return false;
        }
    }
}