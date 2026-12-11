package ir.kharjyar.app.core.nlp

import ir.kharjyar.app.core.money.MoneyUnit
import ir.kharjyar.app.core.text.Digits
import ir.kharjyar.app.data.prefs.Palette
import ir.kharjyar.app.data.prefs.ThemeMode

/** فرمان‌های قطعی تنظیمات؛ محلی اجرا می‌شوند و متن کاربر برای این کارها به سرویس آنلاین نمی‌رود. */
sealed interface SettingsCommand {
 data class Brightness(val mode:ThemeMode):SettingsCommand
 data class Theme(val palette:Palette?,val random:Boolean=false):SettingsCommand
 data class AmountsVisibility(val visible:Boolean):SettingsCommand
 data class Currency(val unit:MoneyUnit):SettingsCommand
 data class Font(val delta:Int=0,val exact:Int?=null):SettingsCommand
 data object Backup:SettingsCommand
 data class AddCategory(val name:String):SettingsCommand
 data class RenameCategory(val oldName:String,val newName:String):SettingsCommand
 data class ToggleCategory(val name:String,val enabled:Boolean):SettingsCommand
 data class DeleteCategory(val name:String):SettingsCommand
 data object ManageCategories:SettingsCommand
}

object SettingsCommandParser {
 private val themeNames=linkedMapOf(
  "روشنای روز" to Palette.VIOLET, "مینیمال شب" to Palette.MINIMAL_NIGHT,
  "مینیمال روز" to Palette.MINIMAL_DAY, "طلای شاهانه" to Palette.GOLD,
  "ساکورا" to Palette.SAKURA, "شکوفه" to Palette.SAKURA, "بنفش" to Palette.VIOLET,
  "یاسی" to Palette.VIOLET, "نیلوفر" to Palette.LOTUS, "اقیانوس" to Palette.OCEAN,
  "آبی" to Palette.OCEAN, "طلایی" to Palette.GOLD, "طلا" to Palette.GOLD,
  "مینیمال" to Palette.MINIMAL_DAY
 )
 private val templateWord = Regex("(?:^|[^\\p{L}\\p{N}])(?:تم|قالب)(?:$|[^\\p{L}\\p{N}])")
 private val amountsWord = Regex("(?:^|[^\\p{L}\\p{N}])(?:اعداد|عددها|عدد|ارقام|مبالغ|مبلغ ها|مبلغ)(?:$|[^\\p{L}\\p{N}])")
 private fun parseAmountsVisibility(v:String):SettingsCommand.AmountsVisibility? {
  if (!amountsWord.containsMatchIn(v)) return null
  // A widget-only request or an account/price question is not a global privacy setting.
  if (listOf("ویجت", "حساب", "بانک", "قبض", "تراکنش", "وام", "چک", "جریمه", "خودرو", "بدهی", "دارایی", "قیمت", "نرخ", "چقدر", "چنده", "چند است", "چیه", "چیست", "چگونه", "چطور", "آیا", "؟", "?")
   .map(Digits::normalizeForMatch).any(v::contains)) return null
  val hide = listOf("مخفی", "پنهان", "غیرفعال", "غیر فعال", "خاموش", "عدم نمایش", "نشان نده", "نشون نده",
   "نمایش نده", "نمایش ندادن", "نشان ندادن", "نشون ندادن", "دیده نشه", "دیده نشود", "نمایش داده نش", "نشان داده نش", "نشون داده نش").any(v::contains) ||
   Regex("(?:نمایش|نشان|نشون).{0,35}(?:نده|نکن|نشود|نشه|نمی)").containsMatchIn(v) ||
   Regex("(?:نذار|نگذار|نمیخوام|نمی خوام).{0,35}(?:نمایش|نشان|نشون)").containsMatchIn(v)
  if (hide) return SettingsCommand.AmountsVisibility(false)
  val show = listOf("نشان بده", "نشون بده", "نمایش بده", "نشان دادن", "نشون دادن", "نمایش دادن",
   "نمایش داده شود", "نمایش داده بشه", "آشکار", "فعال", "روشن کن", "قابل مشاهده", "ببینم")
   .map(Digits::normalizeForMatch).any(v::contains) ||
   Regex("(?:نمایش|نشان|نشون).{0,35}(?:بده|بدهید|شود|بشه)").containsMatchIn(v)
  return if (show) SettingsCommand.AmountsVisibility(true) else null
 }
 fun parse(text:String):SettingsCommand? {
  val v=Digits.normalizeForMatch(text).replace('‌',' ').replace(Regex("\\s+")," ").trim()
  val change=listOf("کن","بذار","قرار بده","تغییر","عوض","بزرگ","کوچک","بگیر","بساز","اضافه").any(v::contains)
  // Match explicit privacy actions before generic brightness words like روشن/خاموش.
  if (amountsWord.containsMatchIn(v) && listOf("فونت", "نوشته", "متن").none(v::contains))
   return parseAmountsVisibility(v)
  if (v.contains("ویجت") && templateWord.containsMatchIn(v)) return null
  // Bare spoken commands apply to the current palette, without selecting a new theme.
  if(v in setOf("تیره", "تاریک", "حالت شب", "دارک"))return SettingsCommand.Brightness(ThemeMode.DARK)
  if(v in setOf("روشن", "حالت روز", "لایت"))return SettingsCommand.Brightness(ThemeMode.LIGHT)
  val templateRequest = templateWord.containsMatchIn(v) && !v.contains("ویجت") &&
   listOf("چیه", "چیست", "کدوم", "چند", "؟", "?").none(v::contains)
  if(templateRequest && (change || v.startsWith("تم ") || v.startsWith("قالب "))) {
   themeNames.entries.firstOrNull { v.contains(Digits.normalizeForMatch(it.key)) }?.let { return SettingsCommand.Theme(it.value) }
   if(v.contains("عوض")||v.contains("تغییر"))return SettingsCommand.Theme(null,random=true)
  }
  if(!change)return null
  if((v.contains("بکاپ")||v.contains("پشتیبان"))&&listOf("بگیر","بساز","تهیه").any(v::contains))return SettingsCommand.Backup
  if(v.contains("دسته بندی")||v.contains("دسته‌بندی")) {
   Regex("(?:نام )?(?:دسته ?بندی|دسته‌بندی) ([^،]+?) را به ([^،]+?) تغییر").find(v)?.let{return SettingsCommand.RenameCategory(it.groupValues[1].trim(),it.groupValues[2].trim())}
   Regex("(?:دسته ?بندی|دسته‌بندی) ([^،]+?) را (غیرفعال|فعال)").find(v)?.let{return SettingsCommand.ToggleCategory(it.groupValues[1].trim(),it.groupValues[2]=="فعال")}
   Regex("(?:دسته ?بندی|دسته‌بندی) ([^،]+?) را حذف").find(v)?.let{return SettingsCommand.DeleteCategory(it.groupValues[1].trim())}
   Regex("(?:دسته ?بندی|دسته‌بندی)(?: جدید)?(?: به نام)? ([^،]+?)(?: را)? (?:اضافه|ایجاد|بساز|ثبت)").find(v)?.groupValues?.getOrNull(1)?.trim()?.takeIf{it.isNotBlank()}?.let{return SettingsCommand.AddCategory(it)}
   return SettingsCommand.ManageCategories
  }
  if(v.contains("واحد پول")||v.contains("ریال")||v.contains("تومان"))return when {
   v.contains("تومان")->SettingsCommand.Currency(MoneyUnit.TOMAN)
   v.contains("ریال")->SettingsCommand.Currency(MoneyUnit.RIAL)
   else->null
  }
  if(v.contains("فونت")||v.contains("نوشته")||v.contains("متن"))return when {
   listOf("بزرگ","افزایش","بیشتر").any(v::contains)->SettingsCommand.Font(delta=10)
   listOf("کوچک","کاهش","کمتر").any(v::contains)->SettingsCommand.Font(delta=-10)
   v.contains("استاندارد")->SettingsCommand.Font(exact=100)
   else->null
  }
  if(v.contains("حالت شب")||v.contains("تیره")||v.contains("دارک"))return SettingsCommand.Brightness(ThemeMode.DARK)
  if(v.contains("حالت روز")||v.contains("روشن")||v.contains("لایت"))return SettingsCommand.Brightness(ThemeMode.LIGHT)
  if(v.contains("حالت سیستم")||v.contains("خودکار"))return SettingsCommand.Brightness(ThemeMode.SYSTEM)
  return null
 }
}
