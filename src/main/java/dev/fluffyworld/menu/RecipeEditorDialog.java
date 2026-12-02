package dev.fluffyworld.menu;

import dev.fluffyworld.item.ItemSpec;
import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.dialog.DialogResponseView;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.input.DialogInput;
import io.papermc.paper.registry.data.dialog.input.TextDialogInput;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickCallback;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;

enum RecipeEditorDialog {
    DETAILS(2, Material.WRITABLE_BOOK, "ผลลัพธ์ หมวด และลำดับ", "item_recipe · category · priority"),
    REQUIRES(3, Material.CHEST, "แก้วัตถุดิบแบบข้อความ", "requires"),
    CONDITIONS(5, Material.COMPARATOR, "เงื่อนไขคราฟต์", "conditions"),
    ACTIONS(6, Material.COMMAND_BLOCK, "คำสั่งเมื่อคราฟต์สำเร็จ", "actions_when_crafted");

    static final String ACTION_PERMISSION = "fluffycrafting.edit.actions";
    private static final int TEXT_LIMIT = 8_192;

    final int slot;
    final Material icon;
    final String title;
    final String field;

    RecipeEditorDialog(int slot, Material icon, String title, String field) {
        this.slot = slot;
        this.icon = icon;
        this.title = title;
        this.field = field;
    }

    Dialog create(Player player, EditSession session, Consumer<DialogResponseView> onClose) {
        List<DialogInput> inputs = switch (this) {
            case DETAILS -> List.of(
                    input("item_recipe", session.result, false),
                    input("category", session.category, false),
                    input("priority", session.priorityText(), false));
            case REQUIRES -> List.of(input(field, String.join("\n", session.requires), true));
            case CONDITIONS -> List.of(input(field, String.join("\n", session.conditions), true));
            case ACTIONS -> List.of(input(field, String.join("\n", session.actions), true));
        };
        String hint = switch (this) {
            case DETAILS -> "ผลลัพธ์ใช้รูปแบบเดียวกับ YAML เว้น priority ว่างเพื่อใช้ลำดับเดิมหรือจัดท้ายหมวดใหม่";
            case REQUIRES -> "วัตถุดิบหนึ่งรายการต่อบรรทัด เช่น DIAMOND;3 หรือ PAPER;1;item_model=pack:ticket";
            case CONDITIONS -> "เงื่อนไขหนึ่งรายการต่อบรรทัด เช่น %vault_eco_balance_fixed% >= 2000";
            case ACTIONS -> "คำสั่งหนึ่งรายการต่อบรรทัด ระบุ [console] หรือ [player] หน้าคำสั่งได้";
        };
        return Dialog.create(builder -> builder.empty()
                .base(DialogBase.builder(Component.text(title))
                        .canCloseWithEscape(false)
                        .body(List.of(DialogBody.plainMessage(Component.text(hint)),
                                DialogBody.plainMessage(Component.text("กดบันทึกสูตรในหน้า editor เพื่อเขียนลงไฟล์ YML"))))
                        .inputs(inputs)
                        .build())
                .type(DialogType.confirmation(
                        button("ยืนยันการแก้ไข", player, onClose),
                        button("กลับ", player, ignored -> onClose.accept(null)))));
    }

    String apply(EditSession session, DialogResponseView response) {
        if (this == DETAILS) {
            String result = response.getText("item_recipe");
            String category = response.getText("category");
            String priority = response.getText("priority");
            if (result == null || category == null || priority == null) {
                return "กรอกข้อมูลสูตรไม่ครบ";
            }
            if (!result.equals(session.result) && !ItemSpec.parse(result).valid()) {
                return "รูปแบบไอเทมผลลัพธ์ไม่ถูกต้อง";
            }
            Integer rank = session.priority;
            if (!priority.equals(session.priorityText())) {
                try {
                    rank = priority.isBlank() ? null : Integer.valueOf(priority.strip());
                } catch (NumberFormatException exception) {
                    return "priority ต้องเป็นจำนวนเต็มตั้งแต่ -2147483648 ถึง 2147483647";
                }
            }
            session.result = result.equals(session.result) ? result : result.strip();
            session.category = category.equals(session.category) ? category : category.strip();
            session.priority = rank;
            return null;
        }

        List<String> existing = switch (this) {
            case REQUIRES -> session.requires;
            case CONDITIONS -> session.conditions;
            case ACTIONS -> session.actions;
            default -> throw new IllegalStateException();
        };
        String value = response.getText(field);
        if (value == null) {
            return "ไม่ได้รับข้อมูลจากฟอร์ม กรุณาเปิดฟอร์มแล้วลองอีกครั้ง";
        }
        if (value.equals(String.join("\n", existing))) {
            return null;
        }
        List<String> lines = Arrays.stream(value.split("\\R")).filter(line -> !line.isBlank()).toList();
        switch (this) {
            case REQUIRES -> {
                for (int i = 0; i < lines.size(); i++) {
                    String line = lines.get(i);
                    if (!existing.contains(line) && !ItemSpec.parse(line).valid()) {
                        return "รูปแบบวัตถุดิบบรรทัดที่ " + (i + 1) + " ไม่ถูกต้อง";
                    }
                }
                session.requires = lines;
            }
            case CONDITIONS -> session.conditions = lines;
            case ACTIONS -> session.actions = lines;
            default -> throw new IllegalStateException();
        }
        return null;
    }

    private static TextDialogInput input(String key, String value, boolean multiline) {
        TextDialogInput.Builder builder = DialogInput.text(key, Component.text(key))
                .width(300).initial(value).maxLength(Math.max(TEXT_LIMIT, value.length()));
        if (multiline) {
            builder.multiline(TextDialogInput.MultilineOptions.create(null, 100));
        }
        return builder.build();
    }

    private static ActionButton button(String label, Player player, Consumer<DialogResponseView> action) {
        return ActionButton.create(Component.text(label), null, 120, DialogAction.customClick((response, audience) -> {
            if (audience instanceof Player clicker && clicker.getUniqueId().equals(player.getUniqueId())) {
                action.accept(response);
            }
        }, ClickCallback.Options.builder().build()));
    }
}
