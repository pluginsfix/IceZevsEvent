package pluginsfix.icezevsevent;

import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;
import pluginsfix.icezevsevent.command.IceZevsEventCommand;
import pluginsfix.icezevsevent.config.EventConfig;
import pluginsfix.icezevsevent.config.LootConfig;
import pluginsfix.icezevsevent.hook.*;
import pluginsfix.icezevsevent.listener.ChestListener;
import pluginsfix.icezevsevent.listener.ProtectionListener;
import pluginsfix.icezevsevent.service.*;
import pluginsfix.icezevsevent.text.Messages;

import java.io.File;

public final class IceZevsEvent extends JavaPlugin {

    private Messages messages;
    private EventConfig eventConfig;
    private LootConfig lootConfig;
    private PlaceholderHook placeholderHook;
    private WorldGuardHook worldGuardHook;
    private HologramProvider hologramProvider;
    private ActionExecutor actionExecutor;
    private SchematicService schematicService;
    private LootService lootService;
    private EventService eventService;
    private ScheduleService scheduleService;

    @Override
    public void onEnable() {
        File schemDir = new File(getDataFolder(), "schematics");
        if (!schemDir.exists()) {
            schemDir.mkdirs();
        }
        File schemFile = new File(schemDir, "ship.schem");
        if (!schemFile.exists()) {
            try {
                saveResource("schematics/ship.schem", false);
            } catch (Exception ignored) {}
        }

        this.messages = new Messages(this);
        this.eventConfig = EventConfig.load(this);
        this.lootConfig = new LootConfig(this);

        this.placeholderHook = new PlaceholderHook();
        this.worldGuardHook = new WorldGuardHook();

        if ("DecentHolograms".equalsIgnoreCase(eventConfig.hologramProvider())
                && getServer().getPluginManager().isPluginEnabled("DecentHolograms")) {
            this.hologramProvider = new DecentHologramsProvider();
        } else {
            this.hologramProvider = new VanillaHologramProvider();
        }

        this.actionExecutor = new ActionExecutor(placeholderHook);
        this.schematicService = new SchematicService(this);
        this.lootService = new LootService(lootConfig);
        this.eventService = new EventService(
                this,
                eventConfig,
                actionExecutor,
                schematicService,
                lootService,
                worldGuardHook,
                hologramProvider
        );
        this.scheduleService = new ScheduleService(this, eventConfig, eventService, actionExecutor);

        PluginCommand cmd = getCommand("icezevsevent");
        if (cmd != null) {
            IceZevsEventCommand executor = new IceZevsEventCommand(eventService, lootConfig, messages, this::reloadAll);
            cmd.setExecutor(executor);
            cmd.setTabCompleter(executor);
        }

        getServer().getPluginManager().registerEvents(new ChestListener(eventService, eventConfig, messages), this);
        getServer().getPluginManager().registerEvents(new ProtectionListener(eventService, eventConfig), this);

        this.scheduleService.start();
    }

    @Override
    public void onDisable() {
        if (scheduleService != null) {
            scheduleService.stop();
        }
        if (eventService != null) {
            eventService.stopEvent();
        }
        if (hologramProvider != null) {
            hologramProvider.removeAll();
        }
    }

    private void reloadAll() {
        if (scheduleService != null) {
            scheduleService.stop();
        }
        this.messages.reload();
        this.eventConfig = EventConfig.load(this);
        this.lootConfig.load();
        this.scheduleService = new ScheduleService(this, eventConfig, eventService, actionExecutor);
        this.scheduleService.start();
    }

    public EventService getEventService() {
        return eventService;
    }
}
