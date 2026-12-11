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
- **Cockpit Telemetry HUD:** แถบคลื่นเสียงเคลื่อนไหวและ Boot Log แบบเรียลไทม์ พร้อมปุ่ม **Sim Connect** และ **Sim Shutdown** สำหรับทดสอบ

---

## วิธี Build เป็นไฟล์ `.apk`

### วิธีที่ A: Build ผ่าน Android Studio (แนะนำ)
1. เปิด **Android Studio** แล้วเลือก **Open** ไปที่โฟลเดอร์ `auto-welcome`
2. รอ Gradle sync ให้เสร็จ
3. กดเมนู **Build > Build Bundle(s) / APK(s) > Build APK(s)**
4. นำไฟล์ `app/build/outputs/apk/debug/app-debug.apk` ไปติดตั้งบนมือถือ Android

### วิธีที่ B: Build อัตโนมัติบน GitHub Actions (ไม่ต้องลง Android Studio บนเครื่อง)
โปรเจกต์นี้มีไฟล์ `.github/workflows/build-apk.yml` เตรียมไว้ให้แล้ว:
1. Push โฟลเดอร์นี้ขึ้น GitHub repository ของคุณ (branch `main` หรือ `master`)
2. เข้าแท็บ **Actions** บน GitHub แล้วรอ workflow `Build Debug APK` ทำงานเสร็จ (หรือกด **Run workflow** เอง)
3. ดาวน์โหลด Artifact ชื่อ `AutoWelcome-debug-apk` มาแตกซิปแล้วติดตั้งบนมือถือ

---

## วิธีใช้งานบนมือถือ
1. ติดตั้งแอป `AutoWelcome` และอนุญาตสิทธิ์ Notification (Android 13+) รวมถึงสิทธิ์ Bluetooth หากต้องการใช้ Per-Car Profiles (Android 12+)
2. กดปุ่ม **Allow** ที่หัวข้อ **Battery Optimization** เพื่อไม่ให้ระบบปิด Service เบื้องหลังทิ้ง
3. กด **+ Add MP3** เพื่อเลือกไฟล์เสียงต้อนรับ (เลือกได้หลายไฟล์)
4. ตั้งค่า Delay (แนะนำ `2.5` วินาที) และเปิดใช้ฟีเจอร์เสริมที่ต้องการ เช่น Boot SFX, Shutdown Sound, Time-of-Day, TTS Briefing หรือ Smart Car Rules
5. กด **Sim Connect** / **Sim Shutdown** เพื่อทดสอบลำดับเสียงและการแสดงผล Telemetry
6. เปิดสวิตช์หลักให้ขึ้นสถานะ **SYSTEM ONLINE** แล้วนำไปเชื่อม Android Auto บนรถได้เลย
