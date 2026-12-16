# NOVA Ranks 1.3.0 — Java / Forge 1.20.1

سورس ماد Java سمت سرور برای Minecraft Forge 1.20.1 و Java 17.

## دو روش اختصاص رنک (برای آزمایش هر دو)
روش بدون ID، با نام گروه:
`/nova player set <player> <rankName> <days>`
نمونه:
`/nova player set Steve gold 30`

روش با ID:
`/nova player setid <player> <rankId> <days>`
نمونه:
`/nova player setid Steve gold 30`

برای رنک دائمی، days را حذف کنید:
`/nova player set Steve gold`
`/nova player setid Steve gold`

در این نسخه ID رنک از نام گروه ساخته می‌شود (برای نمونه gold). تغییر مجوزهای گروه ID را تغییر نمی‌دهد. برای دیدن و کپی ID:
`/nova rank id gold`
`/nova rank list`
در فهرست، روی خط رنک کلیک کنید تا ID کپی شود. هر دو مسیر set و setid برای آزمایش پشتیبانی می‌شوند و در نسخه فعلی ID همان شناسه متنی گروه است، نه UUID جداگانه.

## انقضای خودکار
مدت به روز ذخیره می‌شود. برای یک ماه 30 و سه ماه 90 وارد کنید. پس از پایان زمان، رنک حذف می‌شود و بازیکن به default برمی‌گردد. انقضا در زمان آنلاین بودن بازیکن هر 20 تیک بررسی می‌شود و هنگام ورود نیز بررسی می‌شود. timestamp در فایل ذخیره می‌شود تا پس از ری‌استارت نیز حفظ شود.

## دستورات مجوز
- `/nova rank create <name> <prefix>`
- `/nova rank delete <name>`
- `/nova permission group <rank> add <node>`
- `/nova permission group <rank> remove <node>`
- `/nova permission group <rank> list`
- `/nova permission group <rank> parent <parent>`
- `/nova permission player <player> add <node>`
- `/nova permission player <player> remove <node>`
- `/nova permission player <player> list`
- `/nova permission check <player> <node>`
- `/nova effect <player> <effect> <level> <seconds>`

نمونه node: `novaranks.fly`, `novaranks.chat.color`, `novaranks.*`, `*`.

## ساخت
JDK 17 و Gradle 8.x لازم است. در پوشه پروژه اجرا کنید:
`gradle build`
خروجی در `build/libs/` قرار می‌گیرد.

## محدودیت‌ها
این سیستم از نام‌گذاری و ارث‌بری شبیه LuckPerms استفاده می‌کند، اما با API یا دیتابیس LuckPerms ادغام نشده است.
پنل Inventory فعلی هنوز رابط نمایشی اولیه است؛ مدیریت از طریق دستورات انجام می‌شود.
این سورس در این محیط کامپایل و داخل بازی تست نشده است؛ پیش از سرور اصلی روی محیط آزمایشی بررسی شود.
