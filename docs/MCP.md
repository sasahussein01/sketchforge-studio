# SketchForge Studio MCP

خادم MCP محلي داخل البرنامج يتيح لوكيل (مثل Muse) التحكم في المشاريع بتوكن قوي.

## التفعيل والاتصال

1. افتح SketchForge Studio ← تبويب Forge ← «MCP — تحكم الوكيل بالتوكن».
2. اضغط «تفعيل MCP». سيظهر العنوان المحلي `http://<ip>:8765` وتوكن عشوائي قوي.
3. انسخ كود الاتصال وابعه للوكيل. الوكيل يرسل طلبات HTTP JSON-RPC إلى العنوان
   مع ترويسة `Authorization: Bearer <token>`:
   - `initialize`
   - `tools/list`
   - `tools/call` مع `params: {name, arguments}`
4. أوقف MCP فور انتهائك من نفس الشاشة؛ الإيقاف فوري ويلغي التوكن.

الخادم لا يعمل إلا عند التفعيل الصريح، ويرفض أي طلب بلا توكن صحيح.

## الأدوات

- `list_projects` / `get_project` / `create_project` / `update_project`
  (الاسم، الحزمة، الإصدار، علم الأيقونة المخصصة)
- `list_project_files` / `read_project_file` / `write_project_file`
  (داخل مجلد بيانات المشروع فقط، بلا خروج منه)
- `add_element` / `add_block`: تُحفظ المواصفات في `forge_elements.json` /
  `forge_blocks.json` داخل المشروع لتطبيقها في المحرر.
- `create_custom_block`: يضيف بلوكًا مخصصًا إلى ملف `custom_blocks` للمشروع.
- `set_permissions`: يحفظ قائمة الأذونات المطلوبة في `forge_permissions.json`.
- `build_project`: يسجل طلب بناء؛ التجميع الفعلي بزر Run في المحرر.

## النفق العام (Tunnel)

اختياري وبتحذير أمني داخل البرنامج. البرنامج لا يفتح نفقًا تلقائيًا؛
إن أردت وصولًا من خارج الشبكة المحلية، وجّه خدمة نفق تختارها بنفسك
(مثل Cloudflare Tunnel) إلى المنفذ المحلي، وشارك التوكن مع وكيلك فقط،
وأوقف MCP فور الانتهاء.
