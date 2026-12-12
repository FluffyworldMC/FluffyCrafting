# FluffyCrafting

เมนูคราฟต์สำหรับ Paper และ Folia

## คำสั่ง


| คำสั่ง                                   | สิทธิ์                    | ทำอะไร                |
| ---------------------------------------- | ------------------------- | --------------------- |
| `/fcraft`                                | `fluffycrafting.use`      | เปิดหน้ารายการหมวด    |
| `/fcraft open category <หมวด> [ผู้เล่น]` | `.use` หรือ `.open.other` | เปิดคราฟต์ใน Category |
| `/fcraft open craft <ไฟล์> [ผู้เล่น]`    | `.use` หรือ `.open.other` | เปิดสูตรคราฟต์นั้น    |
| `/fcraft create <ชื่อ>`                  | `.create`                 | สร้างคราฟต์           |
| `/fcraft category create <รหัสหมวด> <ชื่อที่แสดง>` | `.category.create` | สร้างหมวดโดยใช้ไอเทมในมือหลักเป็นไอคอน |
| `/fcraft edit <ไฟล์>`                    | `.edit`                   | แก้ไขคราฟต์           |
| `/fcraft delete <ไฟล์>`                  | `.delete`                 | ลบไฟล์                |
| `/fcraft reload`                         | `.reload`                 | โหลดไฟล์              |


`fluffycrafting.admin` ได้สิทธิ์แอดมิน

ตัวอย่าง `/fcraft category create material_axe &fMaterial Axe` ใช้ไอเทมในมือหลักเป็นไอคอนและใช้ `&fMaterial Axe` เป็นชื่อที่แสดงในเมนู

## โฟลเดอร์สูตร

จัดสูตรไว้ในโฟลเดอร์ย่อยได้ เช่น `craftings/pickaxe/pick1.yml` แล้วใช้ `/fcraft reload` เพื่อโหลดตามตำแหน่งใหม่ หรือสร้างสูตรจากไอเทมในมือด้วย `/fcraft create pickaxe/pick1`

คำสั่งเปิด แก้ไข และลบรับทั้งชื่อเดิม `pick1` และเส้นทาง `pickaxe/pick1` การย้ายไฟล์โดยใช้ชื่อเดิมจะคงหมวดจาก YAML และประวัติคราฟต์ครั้งเดียวไว้ ชื่อไฟล์สูตรต้องไม่ซ้ำกันข้ามโฟลเดอร์ หากพบชื่อซ้ำ ปลั๊กอินจะโหลดไฟล์ที่อยู่ตื้นกว่าก่อนและแจ้งเตือนในคอนโซล

## ชื่อเมนู

`title` ใน `menu/main.yml`, `menu/catergory.yml` และ `menu/crafting.yml` รองรับ PlaceholderAPI ตามผู้เล่นที่เปิดเมนู เช่น `title: "&eCrafting &8| &f%player_name%"` ในเมนูหมวดและหน้าคราฟต์สามารถใช้ `{category}` ร่วมด้วย

## Override ปุ่มในไฟล์สูตร

ใน `craftings/*.yml` ใส่ส่วนของปุ่มที่ต้องการทับค่าใน `menu/crafting.yml` ได้โดยตรง เช่น

```yaml
confirm_crafting:
  item:
    display_name: '&aคราฟต์ไอเทมชิ้นนี้'
    lore:
      - '&7เงื่อนไข'
      - '{conditions}'

back:
  click_actions:
    - 'console_command: dmenu open mmorpg_weapons %player%'

menu:
  category:
    item:
      display_name: '&eหมวด'
```

ค่าที่ไม่ได้ระบุจะใช้จาก `menu/crafting.yml` ต่อ เช่น `material` และ `slots` จึง override เฉพาะชื่อหรือ lore ได้ รองรับ `title`, `fill`, `back`, `preview_crafting`, `categories`, `results`, `next_crafting`, `prev_crafting`, `confirm_crafting` และ `ingredient_crafting` ที่ระดับบนสุด ส่วนคีย์ที่ชนกับข้อมูลสูตร เช่น `category` ให้ใส่ใต้ `menu:` (ไม่รองรับ `rows` ในไฟล์สูตร) ลำดับการทับคือ `default` → หมวด → รายการใน `menu/crafting.yml` → ไฟล์สูตร

## Actions เมื่อกดยืนยันคราฟต์

ใน `config.yml` กำหนดคำสั่งที่รันตอนกดปุ่มยืนยันคราฟต์ได้ โดยใช้รูปแบบเดียวกับ `actions_when_crafted`

```yaml
actions:
  confirm-crafting:
    - "[console] toast send %player% ..."
  craft-success:
    - "[console] toast send %player% ..."
```

- `confirm-crafting` ทำงานทุกครั้งที่กดยืนยันคราฟต์
- คีย์ผลลัพธ์ เช่น `craft-success`, `craft-fail-items`, `craft-fail-soulbound` ทำงานตามผลที่เกิดขึ้น
- ใช้ `[console]` หรือ `[player]` นำหน้าคำสั่ง และรองรับ `%player%` กับ PlaceholderAPI

## Soulbound

วัตถุดิบที่เป็นไอเทม MMOItems และติด soulbound อยู่จะถูกตรวจสอบตอนคราฟต์

- ถ้า soulbound เป็นของผู้เล่นอื่น จะคราฟต์ไม่ได้และแจ้งข้อความ `craft-fail-soulbound`
- ถ้าวัตถุดิบที่ถูกใช้มี soulbound ของผู้เล่น ไอเทมผลจะติด soulbound ของผู้เล่นคนนั้นด้วย โดยใช้ level สูงสุดจากวัตถุดิบที่ใช้
- ถ้าเปิด `soulbound: true` ใต้ `settings:` ไอเทมผล MMOItems จะติด soulbound ของผู้เล่นเสมอ (level 1 ถ้าไม่มีวัตถุดิบที่ติด soulbound) และสลับเปิด-ปิดได้จาก editor

ระบบนี้ทำงานเมื่อเปิดใช้งาน MMOItems เท่านั้น และไอเทมผลต้องเป็นไอเทม MMOItems จึงจะใส่ soulbound ได้

## โมเดลไอเทม

ใน `menu/*.yml` และ `categories.yml` ให้ใส่ `item_model` ในส่วน `item` เช่น

```yaml
item:
  material: PAPER
  item_model: fluffycrafting:menu/craft
```

ใน `craftings/*.yml` ให้ใส่ `item_model=namespace:key` ใน `item_recipe` หรือรายการ `requires` ใช้ได้ทั้งไอเทม Vanilla และ MMOItems

```yaml
item_recipe: 'PAPER;1;item_model=fluffycrafting:recipes/ticket'
requires:
  - 'mmoitems;MATERIAL;RUBY;2;item_model=fluffycrafting:materials/ruby'
settings:
  hide_required_items_flags: true
  no_item: false
  soulbound: false
```

วัตถุดิบ Vanilla ต้องมี `item_model` ตรงกับสูตร ถ้าสูตรไม่ได้ระบุ `item_model` ไอเทมต้องไม่มีโมเดลนี้ สำหรับวัตถุดิบ MMOItems ให้ระบุด้วย `mmoitems;TYPE;ID;จำนวน` และเพิ่ม `item_model` ได้เมื่อสูตรต้องการโมเดลเฉพาะ

เมื่อเปิดปลั๊กอินหรือใช้ `/fcraft reload` ระบบจะแปลง `settings` แบบรายการเป็นคีย์ใต้ `settings:` ในไฟล์สูตรเดิม
