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
```

วัตถุดิบที่ระบุ `item_model` ต้องมีโมเดลตรงกัน สูตรเก่าที่ไม่มี `item_model` ใช้เงื่อนไขเดิมได้ เมื่อเปิดปลั๊กอินหรือใช้ `/fcraft reload` ระบบจะแปลง `settings` แบบรายการเป็นคีย์ใต้ `settings:` ในไฟล์สูตรเดิม
