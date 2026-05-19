package kolyamips.saylayglobal;

import kolyamips.saylayglobal.command.SaylayCommand;
import kolyamips.saylayglobal.hook.ChattyHook;
import kolyamips.saylayglobal.listener.*;
import kolyamips.saylayglobal.service.*;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import org.bukkit.plugin.java.JavaPlugin;

public final class saylayglobal extends JavaPlugin {
    private CheckService checkService;
    private HappyGhastSpeedService happyGhastSpeedService;
    private LoreService loreService;
    private MessageService messageService;
    private SignService signService;
    private ChattyHook chattyHook;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        this.messageService = new MessageService(this);
        this.checkService = new CheckService(this);
        this.happyGhastSpeedService = new HappyGhastSpeedService(this);
        this.loreService = new LoreService(this);
        this.signService = new SignService(this);
        
        this.messageService.load();
        this.signService.load();

        this.chattyHook = new ChattyHook(this);
        this.chattyHook.register();

        registerCommands();
        registerListeners();
    }

    @Override
    public void onDisable() {
        if (messageService != null) messageService.save();
        if (signService != null) signService.save();
        if (checkService != null) checkService.shutdown();
    }

    public CheckService getCheckService() {
        return checkService;
    }

    public MessageService getMessageService() {
        return messageService;
    }

    public SignService getSignService() {
        return signService;
    }

    public LoreService getLoreService() {
        return loreService;
    }

    public HappyGhastSpeedService getHappyGhastSpeedService() {
        return happyGhastSpeedService;
    }

    public boolean isChattyHookEnabled() {
        return chattyHook != null && chattyHook.isEnabled();
    }

    private void registerCommands() {
        getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, event -> {
            new SaylayCommand(this, happyGhastSpeedService).register(event.registrar());
        });
    }

    private void registerListeners() {
        var pm = getServer().getPluginManager();
        pm.registerEvents(new DebugStickListener(this), this);
        pm.registerEvents(new SignFeatherListener(this), this);
        pm.registerEvents(new ConnectionListener(this), this);
        pm.registerEvents(new CheckFreezeListener(this), this);
        pm.registerEvents(new HappyGhastSpeedListener(this, happyGhastSpeedService), this);
        pm.registerEvents(new ChatColorListener(this), this);
    }
}

