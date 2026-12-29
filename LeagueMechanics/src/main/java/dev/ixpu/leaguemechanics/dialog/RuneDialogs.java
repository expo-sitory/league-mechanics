package dev.ixpu.leaguemechanics.dialog;

import dev.ixpu.leaguemechanics.LeagueMechanics;
import dev.ixpu.leaguemechanics.entity.player.PlayerRuneData;
import dev.ixpu.leaguemechanics.entity.player.PlayerStats;
import dev.ixpu.leaguemechanics.rune.paths.RunePath;
import dev.ixpu.leaguemechanics.rune.shards.RuneShard;
import dev.ixpu.leaguemechanics.rune.shards.ShardStats;
import dev.ixpu.leaguemechanics.rune.slots.RuneGroup;
import dev.ixpu.leaguemechanics.rune.slots.RuneSlot;
import dev.ixpu.leaguemechanics.util.CooldownHandler;
import dev.ixpu.leaguemechanics.util.RuneRegistry;
import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.dialog.DialogResponseView;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.input.DialogInput;
import io.papermc.paper.registry.data.dialog.input.SingleOptionDialogInput;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;
import net.kyori.adventure.text.event.ClickCallback;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.entity.Player;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Function;

public class RuneDialogs {
    private static final int BUTTON_WIDTH = 280;
    private static final int INPUT_WIDTH = 300;
    private static final int BODY_WIDTH = 400;
    private static final ClickCallback.Options CLICK_OPTIONS = ClickCallback.Options.builder()
            .uses(1)
            .lifetime(Duration.ofMinutes(15))
            .build();

    private record Option(String id, Component display) {}

    private final LeagueMechanics plugin;
    private final RuneDialogText text;

    public RuneDialogs(LeagueMechanics plugin) {
        this.plugin = plugin;
        this.text = new RuneDialogText(plugin);
    }

    public void open(Player player) {
        player.showDialog(mainMenu(player));
    }

    private Dialog mainMenu(Player player) {
        PlayerRuneData data = data(player);
        ShardStats shards = PlayerStats.getOrCreate(player).getRuneShards(player);

        List<Component> lines = new ArrayList<>();
        lines.add(Component.text("Primary:", NamedTextColor.WHITE));
        lines.add(text.pathDisplay(data != null ? data.getPrimaryPath() : null));
        lines.add(runeDisplay(data != null ? data.getKeystoneRune() : null));
        for (int row = 1; row <= 3; row++) {
            lines.add(runeDisplay(primaryRune(data, row)));
        }
        lines.add(Component.empty());
        lines.add(Component.text("Secondary:", NamedTextColor.WHITE));
        lines.add(text.pathDisplay(data != null ? data.getSecondaryPath() : null));
        lines.add(runeDisplay(data != null ? data.getSecondarySlot1Rune() : null));
        lines.add(runeDisplay(data != null ? data.getSecondarySlot2Rune() : null));
        lines.add(Component.empty());
        lines.add(Component.text("Shards:", NamedTextColor.WHITE));
        lines.add(text.shardStat(shards.getRow1()));
        lines.add(text.shardStat(shards.getRow2()));
        lines.add(text.shardStat(shards.getRow3()));

        List<DialogBody> body = List.of(DialogBody.plainMessage(Component.join(JoinConfiguration.newlines(), lines), BODY_WIDTH));

        List<ActionButton> buttons = List.of(
                button(title("ᴇᴅɪᴛ ᴘʀɪᴍᴀʀʏ"),
                        Component.text("Path, keystone and the three lesser runes"), p -> openPathDropdown(p, true)),
                button(title("ᴇᴅɪᴛ ꜱᴇᴄᴏɴᴅᴀʀʏ"),
                        Component.text("A different path and two lesser runes from different rows"), p -> openPathDropdown(p, false)),
                button(title("ᴇᴅɪᴛ ꜱʜᴀʀᴅꜱ"),
                        Component.text("Small stat bonuses"), p -> p.showDialog(shardsDialog(p))));
        ActionButton close = ActionButton.create(Component.text("Close"), null, BUTTON_WIDTH, null);

        return multiAction(title("ʀᴜɴᴇ ᴘᴀɢᴇ"), body, buttons, close, 1);
    }

    private void openPathDropdown(Player player, boolean primary) {
        PlayerRuneData data = data(player);
        RunePath primaryPath = data != null ? data.getPrimaryPath() : null;
        RunePath current = primary ? primaryPath : (data != null ? data.getSecondaryPath() : null);

        List<Option> options = new ArrayList<>();
        for (RunePath path : RunePath.values()) {
            if (isPathChoosable(path, primary, primaryPath)) {
                options.add(new Option(path.getId(), text.pathDisplay(path)));
            }
        }
        if (options.isEmpty()) {
            notice(player, "There is no path to choose from yet.", this::open);
            return;
        }

        Component message = primary
                ? Component.text("Choose your primary path. Its keystone and three lesser runes come next.", NamedTextColor.GRAY)
                : Component.text("Choose your secondary path. It has to be different from your primary path"
                + (primaryPath != null ? " (" + text.pathName(primaryPath) + ")" : "") + ".", NamedTextColor.GRAY);

        SingleOptionDialogInput input = selectInput("path", Component.empty(), options,
                current != null ? current.getId() : null, false);
        ActionButton next = ActionButton.create(Component.text("Next", NamedTextColor.GREEN), null, 150,
                click((p, view) -> onPathChosen(p, primary, view.getText("path"))));

        player.showDialog(confirmation(title(primary ? "ᴘʀɪᴍᴀʀʏ ᴘᴀᴛʜ" : "ꜱᴇᴄᴏɴᴅᴀʀʏ ᴘᴀᴛʜ"),
                List.of(DialogBody.plainMessage(message, BODY_WIDTH)), List.of(input), next, backButton(150)));
    }

    private boolean isPathChoosable(RunePath path, boolean primary, RunePath primaryPath) {
        if (primary) return !keystones(path).isEmpty();
        return path != primaryPath && hasSecondaryChoices(path);
    }

    private void onPathChosen(Player player, boolean primary, String pathId) {
        RunePath path = pathId == null ? null : RunePath.fromId(pathId);
        PlayerRuneData data = data(player);
        RunePath primaryPath = data != null ? data.getPrimaryPath() : null;
        if (path == null || !isPathChoosable(path, primary, primaryPath)) {
            notice(player, "That path can't be chosen.", this::open);
            return;
        }
        player.showDialog(primary ? primaryDialog(player, path) : secondaryDialog(player, path));
    }

    private Dialog primaryDialog(Player player, RunePath path) {
        PlayerRuneData data = data(player);
        boolean samePath = data != null && data.getPrimaryPath() == path;

        List<DialogBody> body = new ArrayList<>();
        List<DialogInput> inputs = new ArrayList<>();
        List<Integer> rows = new ArrayList<>();

        List<CooldownHandler> keystones = keystones(path);
        body.add(DialogBody.plainMessage(sectionHeader("ᴋᴇʏꜱᴛᴏɴᴇ"), BODY_WIDTH));
        for (CooldownHandler keystone : keystones) {
            body.add(DialogBody.plainMessage(describe(keystone), BODY_WIDTH));
        }
        CooldownHandler currentKeystone = samePath ? data.getKeystoneRune() : null;
        inputs.add(selectInput("keystone", Component.text("Keystone"), options(keystones, this::runeDisplay),
                currentKeystone != null ? currentKeystone.getId() : null));

        for (RuneGroup group : RuneGroup.values()) {
            List<CooldownHandler> runes = lesserRunes(path, group);
            if (runes.isEmpty()) continue;

            body.add(DialogBody.plainMessage(sectionHeader("ʀᴏᴡ " + group.getRow()), BODY_WIDTH));
            for (CooldownHandler rune : runes) {
                body.add(DialogBody.plainMessage(describe(rune), BODY_WIDTH));
            }
            CooldownHandler current = samePath ? primaryRune(data, group.getRow()) : null;
            inputs.add(selectInput("row" + group.getRow(), Component.text("Row " + group.getRow()),
                    options(runes, this::runeDisplay), current != null ? current.getId() : null));
            rows.add(group.getRow());
        }

        ActionButton confirm = ActionButton.create(Component.text("Confirm", NamedTextColor.GREEN), null, 150,
                click((p, view) -> confirmPrimary(p, path, view.getText("keystone"), rows, view)));
        return confirmation(title(text.pathName(path)).color(text.pathColor(path)), body, inputs, confirm, backButton(150));
    }

    private void confirmPrimary(Player player, RunePath path, String keystoneId, List<Integer> rows, DialogResponseView view) {
        if (keystoneId == null) {
            open(player);
            return;
        }
        List<String> chosen = new ArrayList<>();
        for (int i = 0; i < rows.size(); i++) {
            if (rows.get(i) != i + 1) break;
            String id = view.getText("row" + rows.get(i));
            if (id == null) {
                open(player);
                return;
            }
            chosen.add(id);
        }

        PlayerRuneData before = data(player);
        boolean pathChanged = before == null || before.getPrimaryPath() != path;

        player.performCommand("lm runes select primary " + path.getId() + " " + keystoneId
                + (chosen.isEmpty() ? "" : " " + String.join(" ", chosen)));

        PlayerRuneData after = data(player);
        boolean applied = after != null && after.getPrimaryPath() == path
                && after.getKeystoneRune() != null && after.getKeystoneRune().getId().equals(keystoneId);
        for (int i = 0; applied && i < chosen.size(); i++) {
            CooldownHandler rune = primaryRune(after, i + 1);
            applied = rune != null && rune.getId().equals(chosen.get(i));
        }
        if (!applied) {
            notice(player, "The primary runes were not applied. Check the chat for the reason.", this::open);
            return;
        }

        if (pathChanged) clearStaleLesserRunes(player, path);
        open(player);
    }

    private void clearStaleLesserRunes(Player player, RunePath path) {
        PlayerRuneData data = data(player);
        if (data == null) return;
        UUID uuid = player.getUniqueId();
        RuneSlot[] slots = {RuneSlot.PRIMARY_SLOT_1, RuneSlot.PRIMARY_SLOT_2, RuneSlot.PRIMARY_SLOT_3};
        for (int row = 1; row <= 3; row++) {
            CooldownHandler rune = primaryRune(data, row);
            if (rune == null || rune.getPath() == path) continue;
            rune.onDisable(player);
            setPrimaryRune(data, row, null);
            plugin.getRunePersistence().savePrimaryRuneSlot(uuid, slots[row - 1], null);
        }
    }

    private boolean hasSecondaryChoices(RunePath path) {
        return lesserRunes(path, null).stream().map(CooldownHandler::getGroup).distinct().count() >= 2;
    }

    private Dialog secondaryDialog(Player player, RunePath path) {
        List<CooldownHandler> runes = lesserRunes(path, null);
        PlayerRuneData data = data(player);

        String first = runes.get(0).getId();
        String second = runes.stream().filter(r -> r.getGroup() != runes.get(0).getGroup()).findFirst().orElse(runes.get(0)).getId();
        if (data != null && data.getSecondaryPath() == path
                && data.getSecondarySlot1Rune() != null && data.getSecondarySlot2Rune() != null) {
            first = data.getSecondarySlot1Rune().getId();
            second = data.getSecondarySlot2Rune().getId();
        }

        List<DialogBody> body = new ArrayList<>();
        body.add(DialogBody.plainMessage(Component.text("Pick two lesser runes from different rows.", NamedTextColor.GRAY), BODY_WIDTH));
        for (RuneGroup group : RuneGroup.values()) {
            List<CooldownHandler> rowRunes = lesserRunes(path, group);
            if (rowRunes.isEmpty()) continue;
            body.add(DialogBody.plainMessage(sectionHeader("ʀᴏᴡ " + group.getRow()), BODY_WIDTH));
            for (CooldownHandler rune : rowRunes) {
                body.add(DialogBody.plainMessage(describe(rune), BODY_WIDTH));
            }
        }

        Function<CooldownHandler, Component> display = rune ->
                Component.text("ʀᴏᴡ " + rune.getGroup().getRow() + " · ", NamedTextColor.GRAY).append(runeDisplay(rune));
        List<DialogInput> inputs = List.of(
                selectInput("slot1", Component.text("Slot 1"), options(runes, display), first),
                selectInput("slot2", Component.text("Slot 2"), options(runes, display), second));

        ActionButton confirm = ActionButton.create(Component.text("Confirm", NamedTextColor.GREEN), null, 150,
                click((p, view) -> confirmSecondary(p, path, view.getText("slot1"), view.getText("slot2"))));
        return confirmation(title(text.pathName(path)).color(text.pathColor(path)), body, inputs, confirm, backButton(150));
    }

    private void confirmSecondary(Player player, RunePath path, String firstId, String secondId) {
        if (firstId == null || secondId == null) {
            open(player);
            return;
        }
        CooldownHandler first = RuneRegistry.getInstance().getRune(firstId);
        CooldownHandler second = RuneRegistry.getInstance().getRune(secondId);
        if (first == null || second == null) {
            open(player);
            return;
        }
        if (first.getGroup() == second.getGroup()) {
            notice(player, "Both lesser runes are from row " + first.getGroup().getRow()
                    + ". Pick runes from different rows.", p -> p.showDialog(secondaryDialog(p, path)));
            return;
        }

        player.performCommand("lm runes select secondary " + path.getId() + " " + firstId + " " + secondId);

        PlayerRuneData data = data(player);
        boolean applied = data != null && data.getSecondaryPath() == path
                && data.getSecondarySlot1Rune() != null && data.getSecondarySlot1Rune().getId().equals(firstId)
                && data.getSecondarySlot2Rune() != null && data.getSecondarySlot2Rune().getId().equals(secondId);
        if (!applied) {
            notice(player, "The secondary runes were not applied. Check the chat for the reason.", this::open);
            return;
        }
        open(player);
    }

    private Dialog shardsDialog(Player player) {
        ShardStats shards = PlayerStats.getOrCreate(player).getRuneShards(player);
        RuneShard[] current = {shards.getRow1(), shards.getRow2(), shards.getRow3()};

        List<DialogInput> inputs = new ArrayList<>();
        for (int row = 1; row <= 3; row++) {
            List<Option> options = new ArrayList<>();
            String initial = null;
            for (RuneShard shard : RuneShard.values()) {
                if (shard.getRowNumber() != row) continue;
                String id = String.valueOf(shardOption(shard));
                options.add(new Option(id, text.shardStat(shard)));
                if (shard == current[row - 1]) initial = id;
            }
            inputs.add(selectInput("shard" + row, Component.empty(), options, initial, false));
        }

        ActionButton confirm = ActionButton.create(Component.text("Confirm", NamedTextColor.GREEN), null, 150,
                click((p, view) -> confirmShards(p, view)));
        return confirmation(title("ʀᴜɴᴇ ꜱʜᴀʀᴅꜱ"), List.of(), inputs, confirm, backButton(150));
    }

    private void confirmShards(Player player, DialogResponseView view) {
        for (int row = 1; row <= 3; row++) {
            String option = view.getText("shard" + row);
            if (option != null) {
                player.performCommand("lm runes select shards " + row + " " + option);
            }
        }
        open(player);
    }

    private int shardOption(RuneShard shard) {
        return Integer.parseInt(shard.getOptionId().substring("option-".length()));
    }

    private Dialog multiAction(Component title, List<DialogBody> body, List<ActionButton> buttons, ActionButton exit, int columns) {
        DialogBase base = DialogBase.builder(title).canCloseWithEscape(true).body(body).build();
        return Dialog.create(builder -> builder.empty().base(base).type(DialogType.multiAction(buttons, exit, columns)));
    }

    private Dialog confirmation(Component title, List<DialogBody> body, List<DialogInput> inputs, ActionButton yes, ActionButton no) {
        DialogBase base = DialogBase.builder(title).canCloseWithEscape(true).body(body).inputs(inputs).build();
        return Dialog.create(builder -> builder.empty().base(base).type(DialogType.confirmation(yes, no)));
    }

    private void notice(Player player, String message, Consumer<Player> next) {
        ActionButton ok = button(Component.text("OK"), null, next);
        DialogBase base = DialogBase.builder(title("ʀᴜɴᴇ ᴘᴀɢᴇ"))
                .canCloseWithEscape(true)
                .body(List.of(DialogBody.plainMessage(Component.text(message, NamedTextColor.RED), BODY_WIDTH)))
                .build();
        player.showDialog(Dialog.create(builder -> builder.empty().base(base).type(DialogType.notice(ok))));
    }

    private ActionButton button(Component label, Component tooltip, Consumer<Player> onClick) {
        return ActionButton.create(label, tooltip, BUTTON_WIDTH, click((p, view) -> onClick.accept(p)));
    }

    private ActionButton backButton(int width) {
        return ActionButton.create(Component.text("Back"), null, width, click((p, view) -> open(p)));
    }

    private DialogAction click(java.util.function.BiConsumer<Player, DialogResponseView> handler) {
        return DialogAction.customClick((view, audience) -> {
            if (audience instanceof Player player) handler.accept(player, view);
        }, CLICK_OPTIONS);
    }

    private SingleOptionDialogInput selectInput(String key, Component label, List<Option> options, String initialId) {
        return selectInput(key, label, options, initialId, true);
    }

    private SingleOptionDialogInput selectInput(String key, Component label, List<Option> options, String initialId, boolean labelVisible) {
        List<SingleOptionDialogInput.OptionEntry> entries = new ArrayList<>();
        boolean initialSet = false;
        for (Option option : options) {
            boolean initial = !initialSet && option.id().equals(initialId);
            if (initial) initialSet = true;
            entries.add(SingleOptionDialogInput.OptionEntry.create(option.id(), option.display(), initial));
        }
        if (!initialSet && !options.isEmpty()) {
            entries.set(0, SingleOptionDialogInput.OptionEntry.create(options.get(0).id(), options.get(0).display(), true));
        }
        return DialogInput.singleOption(key, INPUT_WIDTH, entries, label, labelVisible);
    }

    private List<Option> options(List<CooldownHandler> runes, Function<CooldownHandler, Component> display) {
        List<Option> options = new ArrayList<>();
        for (CooldownHandler rune : runes) options.add(new Option(rune.getId(), display.apply(rune)));
        return options;
    }

    private Component title(String raw) {
        return Component.text(raw, NamedTextColor.LIGHT_PURPLE);
    }

    private Component sectionHeader(String raw) {
        return Component.text(raw, NamedTextColor.WHITE).decorate(TextDecoration.BOLD);
    }

    private Component runeDisplay(CooldownHandler rune) {
        if (rune == null) return Component.text("none", NamedTextColor.GRAY);
        boolean lesser = rune.isLesserRune();
        String icon = text.icon((lesser ? "rune-slots." : "keystones.") + rune.getId());
        String name = lesser ? text.lesserName(rune.getId()) : text.keystoneName(rune.getId());
        return Component.text(icon + " ", NamedTextColor.WHITE).append(Component.text(name, text.pathAccent(rune.getPath())));
    }

    private Component describe(CooldownHandler rune) {
        Component description = rune.isLesserRune() ? text.lesserDescription(rune.getId()) : text.keystoneDescription(rune.getId());
        return runeDisplay(rune).append(Component.text(": ", NamedTextColor.GRAY)).append(description);
    }

    private PlayerRuneData data(Player player) {
        return plugin.getRuneManager().getPlayerRuneData(player);
    }

    private CooldownHandler primaryRune(PlayerRuneData data, int row) {
        if (data == null) return null;
        return switch (row) {
            case 1 -> data.getPrimarySlot1Rune();
            case 2 -> data.getPrimarySlot2Rune();
            case 3 -> data.getPrimarySlot3Rune();
            default -> null;
        };
    }

    private void setPrimaryRune(PlayerRuneData data, int row, CooldownHandler rune) {
        switch (row) {
            case 1 -> data.setPrimarySlot1Rune(rune);
            case 2 -> data.setPrimarySlot2Rune(rune);
            case 3 -> data.setPrimarySlot3Rune(rune);
            default -> { }
        }
    }

    private List<CooldownHandler> keystones(RunePath path) {
        List<CooldownHandler> list = new ArrayList<>();
        for (CooldownHandler rune : RuneRegistry.getInstance().getAllRunes().values()) {
            if (rune.getPath() == path && rune.getSlot() == RuneSlot.KEYSTONE) list.add(rune);
        }
        list.sort(Comparator.comparingInt((CooldownHandler r) -> text.order(r.getId())).thenComparing(CooldownHandler::getId));
        return list;
    }

    private List<CooldownHandler> lesserRunes(RunePath path, RuneGroup group) {
        List<CooldownHandler> list = new ArrayList<>();
        for (CooldownHandler rune : RuneRegistry.getInstance().getAllRunes().values()) {
            if (rune.isLesserRune() && rune.getPath() == path && (group == null || rune.getGroup() == group)) list.add(rune);
        }
        list.sort(Comparator.comparingInt((CooldownHandler r) -> r.getGroup().getRow())
                .thenComparingInt(r -> text.order(r.getId()))
                .thenComparing(CooldownHandler::getId));
        return list;
    }
}