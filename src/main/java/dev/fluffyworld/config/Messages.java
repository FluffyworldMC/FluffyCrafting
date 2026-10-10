package dev.fluffyworld.config;

import dev.fluffyworld.util.Text;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.util.LinkedHashMap;
import java.util.Map;

public final class Messages {

    private final Map<String, String> lines;

    private Messages(Map<String, String> lines) {
        this.lines = lines;
    }

    public static Messages load(File file) {
        Map<String, String> lines = new LinkedHashMap<>(defaults());
        if (file.exists()) {
            YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
            for (String key : yaml.getKeys(false)) {
                String value = yaml.getString(key);
                if (value != null) {
                    lines.put(key, value);
                }
            }
        }
        return new Messages(lines);
    }

    public void send(CommandSender sender, String key, String... pairs) {
        Text.send(sender, format(key, pairs));
    }

    public String format(String key, String... pairs) {
        String text = lines.getOrDefault(key, key);
        String prefix = lines.getOrDefault("prefix", "");
        text = text.replace("{prefix}", "");
        for (int i = 0; i + 1 < pairs.length; i += 2) {
            text = text.replace("{" + pairs[i] + "}", pairs[i + 1]);
        }
        if (!"prefix".equals(key) && prefix != null && !prefix.isEmpty()) {
            text = prefix + text;
        }
        return text;
    }

    public String line(String key, String... pairs) {
        String text = lines.getOrDefault(key, "");
        text = text.replace("{prefix}", "");
        for (int i = 0; i + 1 < pairs.length; i += 2) {
            text = text.replace("{" + pairs[i] + "}", pairs[i + 1]);
        }
        return text;
    }

    private static Map<String, String> defaults() {
        Map<String, String> lines = new LinkedHashMap<>();
        lines.put("prefix", "&6FluffyCrafting &8» &7");
        lines.put("no-permission", "&cคุณไม่มีสิทธิ์ใช้คำสั่งนี้");
        lines.put("players-only", "&cคำสั่งนี้ใช้ได้เฉพาะผู้เล่น");
        lines.put("player-not-found", "&cไม่พบผู้เล่น &e{player}");
        lines.put("category-not-found", "&cไม่พบหมวด &e{category}");
        lines.put("recipe-not-found", "&cไม่พบสูตร &e{recipe}");
        lines.put("menu-not-found", "&cหมวด &e{category} &cยังไม่มีเมนู");
        lines.put("hold-item", "&cถือไอเทมในมือหลักก่อน");
        lines.put("invalid-name", "&cชื่อใช้ได้แค่ตัวอักษร ตัวเลข _ และ -");
        lines.put("file-exists", "&cมีไฟล์ &e{name} &cอยู่แล้ว");
        lines.put("created", "&aสร้างสูตร &e{name} &aแล้ว เลือกหมวดตอนแก้ไข");
        lines.put("deleted", "&aลบสูตร &e{name} &aแล้ว");
        lines.put("reloaded", "&aโหลดคอนฟิกใหม่แล้ว");
        lines.put("craft-success", "&aคราฟต์สำเร็จ");
        lines.put("craft-fail-condition", "&cคุณยังไม่ผ่านเงื่อนไข");
        lines.put("craft-fail-items", "&cวัตถุดิบไม่ครบ");
        lines.put("craft-fail-space", "&cกระเป๋าเต็ม วางของไม่ไหว");
        lines.put("craft-fail-result", "&cสร้างไอเทมผลไม่ได้");
        lines.put("edit-saved", "&aบันทึกสูตร &e{name} &aหมวด &e{category}");
        lines.put("edit-category", "&aเลือกหมวด &e{category}");
        lines.put("no-category", "&cยังไม่มีหมวดใน categories.yml");
        lines.put("edit-need-result", "&cวางไอเทมผลในช่องผลลัพธ์ก่อนเซฟ");
        lines.put("edit-fail", "&cบันทึกสูตรไม่สำเร็จ");
        lines.put("one-time-error", "&cคุณได้คราฟต์สูตรนี้แล้ว");
        lines.put("ingredient-amount", "&7ต้องการจำนวน: {status}{required}/{owned}");
        lines.put("data-loading", "&cข้อมูลคราฟต์ยังโหลดไม่เสร็จ");
        lines.put("usage",
                "&e/fcraft &7| &eopen category <category> [player] &7| &eopen craft <file> [player] &7| &ecreate <name> &7| &eedit <file> &7| &edelete <file> &7| &ereload");
        return lines;
    }
}
