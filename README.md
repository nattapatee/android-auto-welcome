# AutoWelcome

แอป Android สำหรับเล่นไฟล์เสียง MP3 ต้อนรับอัตโนมัติ (เช่น *"System all green"*) ทันทีที่มือถือเชื่อมต่อกับ **Android Auto** ทั้งแบบสายและ Wireless พร้อมฟีเจอร์สไตล์ Cockpit HUD

## ฟีเจอร์หลัก
- **Android Auto Link Monitor:** ตรวจจับการเชื่อมต่อผ่าน `CarConnection` API (`androidx.car.app`) พร้อมตั้ง Delay (`0.0–8.0` วินาที) และ Cooldown (`0–120` วินาที)
- **Boot SFX + Voice Sequence:** เล่นเสียงเอฟเฟกต์เปิดระบบ (หรือ `default_scifi_chime`) ต่อด้วยเสียงพูดหลักอัตโนมัติโดยไม่ต้องตัดต่อไฟล์รวมกัน
- **Shutdown Sound:** เล่นเสียงปิดระบบเมื่อตัดการเชื่อมต่อจาก Android Auto (มีเสียง Power-Down Chime เริ่มต้นให้ในตัว)
- **Time-of-Day Profiles:** แยกเสียงต้อนรับอัตโนมัติตามช่วงเวลา เช้า (`05:00–11:59`), บ่าย (`12:00–17:59`), กลางคืน (`18:00–04:59`)
- **AI Voice Briefing (TTS):** อ่านสคริปต์ต่อท้ายด้วย Text-to-Speech พร้อมปรับ Pitch / Speed และตัวแปร `{battery}`, `{time}`, `{period}`
- **Low Battery Warning:** ถ้าแบตมือถือต่ำกว่าเกณฑ์ (เช่น 20%) และไม่ได้ชาร์จ จะสลับไปเล่นเสียงเตือนทันที
- **Call-Aware Skip & Auto-Resume Media:** ข้ามการเล่นเสียงอัตโนมัติหากกำลังคุยโทรศัพท์อยู่ และส่งคำสั่ง Play เพลงต่อให้อัตโนมัติหลังเสียงจบ
- **Per-Car Bluetooth Profiles:** ผูกอุปกรณ์ Bluetooth ของรถแต่ละคันกับไฟล์ MP3 เฉพาะคัน (ต้องอนุญาตสิทธิ์ `BLUETOOTH_CONNECT` บน Android 12+)
- **Cockpit Telemetry HUD:** แถบคลื่นเสียงเคลื่อนไหวและ Boot Log แบบเรียลไทม์ พร้อมปุ่ม **จำลองต่อรถ** และ **จำลองถอดสาย** สำหรับทดสอบ
- **คลังเสียงในตัว 19 เสียง:** เลือกได้ทุกช่อง (ต้อนรับ, Boot, เตือนแบตต่ำ, ปิดระบบ, ช่วงเวลา, แยกตามรถ) พร้อมปุ่มฟังตัวอย่าง ใช้ร่วมกับไฟล์เสียงของคุณเองได้

## หน้าจอ
แอปแบ่งเป็น 4 แท็บด้านล่าง
- **หน้าหลัก:** ปุ่มเปิด/ปิดระบบขนาดใหญ่ สถานะการเชื่อมต่อ ปุ่มทดสอบ Telemetry และสรุปลำดับเสียงที่จะเล่น
- **เสียง:** เลือกเสียงแต่ละจังหวะ (แตะเพื่อเปิดตัวเลือก มีตัวกรองตามหมวดและฟังตัวอย่างได้) จัดการไฟล์ของฉัน และดูคลังเสียงในตัว
- **ฟีเจอร์:** เสียงตามช่วงเวลา, เสียงพูดรายงาน (TTS), กฎอัจฉริยะ และเสียงแยกตามรถ
- **ตั้งค่า:** Delay, Cooldown, ระดับเสียง, ช่องทางเสียง, เปิดเองหลังรีสตาร์ท และการอนุญาตทำงานเบื้องหลัง

แถบ "กำลังเล่น" จะขึ้นเหนือแถบแท็บเมื่อมีเสียงดังอยู่ กดหยุดได้ทุกหน้า

## เสียงในตัว
เสียงทั้งหมดสังเคราะห์จากโค้ดใน `tools/generate_sounds.py` (Python + numpy) จึงไม่ติดลิขสิทธิ์ ไฟล์อยู่ใน `app/src/main/res/raw/`

| หมวด | เสียง |
| --- | --- |
| ต้อนรับ / Boot | Sci-Fi Chime (เดิม), HUD Boot Sweep, All Green, Cockpit Ready, Warp Engage, Ignition Pulse, Data Handshake, Retro 8-bit Start, Soft Bell |
| เสียงเตือน | Warning Chime (เดิม), Double Beep, Power Low, Soft Klaxon, Radar Ping |
| ปิดระบบ | Power-Down Chime (เดิม), Power-Down Sweep, System Offline, Goodbye Chime, Night Fade |

สร้างใหม่ได้ด้วย `pip install numpy && python3 tools/generate_sounds.py`

ค่าที่บันทึกในเครื่องเก็บเสียงในตัวเป็น `builtin:<ชื่อไฟล์>` ส่วนไฟล์ของผู้ใช้เก็บเป็น content URI เหมือนเดิม

---

## วิธี Build เป็นไฟล์ `.apk`

### วิธีที่ A: Build ผ่าน Android Studio (แนะนำ)
1. เปิด **Android Studio** แล้วเลือก **Open** ไปที่โฟลเดอร์ `auto-welcome`
2. รอ Gradle sync ให้เสร็จ
3. กดเมนู **Build > Build Bundle(s) / APK(s) > Build APK(s)**
4. นำไฟล์ `app/build/outputs/apk/debug/app-debug.apk` ไปติดตั้งบนมือถือ Android

### วิธีที่ B: Build อัตโนมัติบน GitHub Actions (ไม่ต้องลง Android Studio บนเครื่อง)
โปรเจกต์นี้มีไฟล์ `.github/workflows/build-apk.yml` เตรียมไว้ให้แล้ว:
1. Push โฟลเดอร์นี้ขึ้น GitHub repository ของคุณ (branch `main` หรือ `master`) หรือเปิด Pull Request
2. เข้าแท็บ **Actions** บน GitHub แล้วรอ workflow `Build Debug APK` ทำงานเสร็จ (หรือกด **Run workflow** เอง)
3. ดาวน์โหลด Artifact ชื่อ `AutoWelcome-debug-apk` มาแตกซิปแล้วติดตั้งบนมือถือ

---

## วิธีใช้งานบนมือถือ
1. ติดตั้งแอป `AutoWelcome` และอนุญาตสิทธิ์ Notification (Android 13+) รวมถึงสิทธิ์ Bluetooth หากต้องการใช้ Per-Car Profiles (Android 12+)
2. ถ้าหน้าหลักขึ้นแถบเตือนเรื่องประหยัดแบต กด **แก้ไข** เพื่อไม่ให้ระบบปิด Service เบื้องหลังทิ้ง
3. ไปที่แท็บ **เสียง** แตะแต่ละช่องเพื่อเลือกเสียงในตัว หรือกด **เพิ่มไฟล์เสียง** เพื่อใช้ไฟล์ของคุณเอง (เลือกได้หลายไฟล์)
4. ตั้งค่า Delay ในแท็บ **ตั้งค่า** (แนะนำ `2.5` วินาที) และเปิดฟีเจอร์เสริมในแท็บ **ฟีเจอร์**
5. กด **จำลองต่อรถ** / **จำลองถอดสาย** ในหน้าหลักเพื่อทดสอบลำดับเสียง
6. แตะปุ่มเปิดระบบให้ขึ้น **SYSTEM ONLINE** แล้วนำไปเชื่อม Android Auto บนรถได้เลย
