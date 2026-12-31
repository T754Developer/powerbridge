# Power Bridge (0.1.0, ยังไม่เคยคอมไพล์หรือทดสอบ)

แปลงไฟ Create: Electro Energetics (DC / 3 เฟส) เป็น DC ของ Create: Power Grid
สำหรับ Minecraft 1.21.1 NeoForge

## Build
- บน GitHub: push แล้วดูแท็บ Actions โหลด jar จาก artifact `powerbridge-jar`
- ในเครื่อง (Java 21): ติดตั้ง Gradle 8.14 แล้วรัน `gradle build` (Gradle ดาวน์โหลด dependency เวอร์ชันที่ pin ไว้และตรวจ SHA-512 ให้อัตโนมัติ)
- เปิดเกมทดสอบ: `gradle runClient`

## ใช้งาน
- ด้านเหนือ (ปุ่มสีทอง): สายของ Electro Energetics
- ด้านใต้: ขั้วของ Power Grid (แดง +, ดำ -)
- เลื่อนตั้งแรงดันที่ด้านข้างของบล็อก, มีสัญญาณเรดสโตน = ปิด
- บล็อกยังหมุนทิศไม่ได้

## รายการทดสอบ
1. เกมเปิดขึ้น และเห็นบล็อกในแท็บ Redstone
2. ต่อสาย CEE และสาย PG กับบล็อกเดียวกันได้
3. จ่าย DC เข้า แล้วหลอดไฟ PG ติด
4. ปรับแรงดันแล้วความสว่างเปลี่ยน
5. โหลดเกินกำลัง แรงดันตก ไม่มีไฟฟรี
6. ทุบบล็อกแล้วสายหลุด ไม่ error
7. ต่อ 3 เฟส (ถ้าค่าแกว่ง ให้เพิ่ม microTicks ใน config ของ CEE)
