# ผู้ยิ่งใหญ่ที่ถูกลืม (The Forgotten Great One) — Forge 1.20.1

ซอร์สโค้ดมอดครบชุด (ยังไม่ได้คอมไพล์/ทดสอบในเกม เพราะสภาพแวดล้อมที่สร้างไม่มี Java)

## วิธีทำเป็น .jar
1. ติดตั้ง **JDK 17**
2. ดาวน์โหลด **Forge MDK 1.20.1** (47.3.0+) จาก https://files.minecraftforge.net แล้วแตกไฟล์
3. คัดลอก `mod/src/main` ทั้งโฟลเดอร์ไปทับ `<MDK>/src/main`
   (ลบ `ExampleMod` ใน MDK ออก ถ้ามี) — หรือใช้ `build.gradle` ที่อยู่ใน `mod/` แทน
4. รัน `./gradlew build` (Windows: `gradlew.bat build`)
5. ได้ไฟล์ที่ `build/libs/forgottensheep-1.20.1-1.0.0.jar` → ใส่ในโฟลเดอร์ `mods`

ทดสอบด้วย IDE: `./gradlew runClient`

## โครงสร้าง
| ไฟล์ | หน้าที่ |
|---|---|
| `Config.java` | ตัวเลขทั้งหมด (HP, ตัวคูณดาเมจ, รีเจน ฯลฯ) |
| `entity/GreatSheepEntity` | แกะ “อยากยิ่งใหญ่” เพื่อนตามตัว ลูบหัวได้ ปกป้องเจ้าของ |
| `entity/ForgottenGuardianEntity` | บอส 3 ร่าง ท่าโจมตี บทพูด ไม้ตาย แปลงป่า |
| `event/PetEvents` | เกิดตอนเข้าเกม, คำเตือน, นับการฆ่า, เกิดใหม่, ครั้งที่ 10 → บอส, รางวัลหลังฆ่าเอนเดอร์ดราก้อน |
| `event/ArmorEvents` | บัฟเซ็ตเกราะ, บิน, คลื่นพลัง |
| `util/HandPowers` | พลังสิบสองกร (ใช้ทั้งบอสและผู้เล่น) |
| `client/GuardianModel` | โมเดล 3D ของบอสทั้งสามร่างเขียนด้วยโค้ด |
| `tools/gen_assets.mjs` | สร้างเท็กซ์เจอร์ / โมเดลไอเทม / ไฟล์ภาษา (`node mod/tools/gen_assets.mjs`) |

## คำสั่งทดสอบ (OP)
`/forgottensheep summon | boss | phase <1-3> | kills <0-9> | reset`
