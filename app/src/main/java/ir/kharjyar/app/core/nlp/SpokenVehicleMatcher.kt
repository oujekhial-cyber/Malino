package ir.kharjyar.app.core.nlp

import ir.kharjyar.app.core.sms.IranianPlateMatcher
import ir.kharjyar.app.core.text.Digits
import ir.kharjyar.app.data.db.VehicleEntity

/** Local and deliberately conservative: conflicting names/plates never select a different car. */
object SpokenVehicleMatcher {
    data class Plate(val left:String, val letter:String, val serial:String, val iran:String?) {
        fun matches(saved: IranianPlateMatcher.Plate):Boolean = left==saved.leftTwo && letter==saved.letter &&
            serial==saved.serialThree && (iran==null || iran==saved.iranCode)
    }
    private val letters=mapOf(
        "الف" to "ا", "ا" to "ا", "ب" to "ب", "به" to "ب", "بی" to "ب", "پ" to "پ", "په" to "پ",
        "ت" to "ت", "ته" to "ت", "ث" to "ث", "ثه" to "ث", "ج" to "ج", "جیم" to "ج",
        "چ" to "چ", "چیم" to "چ", "ح" to "ح", "حه" to "ح", "خ" to "خ", "خه" to "خ",
        "د" to "د", "دال" to "د", "ر" to "ر", "ره" to "ر", "ز" to "ز", "زه" to "ز",
        "ژ" to "ژ", "ژه" to "ژ", "س" to "س", "سین" to "س", "ش" to "ش", "شین" to "ش",
        "ص" to "ص", "صاد" to "ص", "ض" to "ض", "ضاد" to "ض", "ط" to "ط", "طا" to "ط",
        "ظ" to "ظ", "ظا" to "ظ", "ع" to "ع", "عین" to "ع", "غ" to "غ", "غین" to "غ",
        "ف" to "ف", "فه" to "ف", "ق" to "ق", "قاف" to "ق", "ک" to "ک", "کاف" to "ک",
        "گ" to "گ", "گاف" to "گ", "ل" to "ل", "لام" to "ل", "م" to "م", "میم" to "م",
        "ن" to "ن", "نون" to "ن", "و" to "و", "واو" to "و", "ه" to "ه", "ها" to "ه",
        "ی" to "ی", "یه" to "ی", "♿" to "♿"
    )
    private val digits=mapOf("صفر" to 0, "یک" to 1, "یه" to 1, "دو" to 2, "سه" to 3, "چهار" to 4,
        "پنج" to 5, "شش" to 6, "شیش" to 6, "هفت" to 7, "هشت" to 8, "نه" to 9)
    private val numberWords=(digits.keys+setOf("ده","یازده","دوازده","سیزده","چهارده","پانزده","پونزده","شانزده","شونزده",
        "هفده","هجده","هیجده","نوزده","بیست","سی","چهل","پنجاه","شصت","هفتاد","هشتاد","نود",
        "صد","یکصد","دویست","سیصد","چهارصد","پانصد","پونصد","ششصد","شیشصد","هفتصد","هشتصد","نهصد","و"))
    private fun isNumberToken(s:String)=s.all(Char::isDigit)||s in numberWords
    private fun number(tokens:List<String>, width:Int):String? {
        if(tokens.isEmpty()||tokens.first()=="و"||tokens.last()=="و") return null
        if(tokens.size==1 && tokens[0].all(Char::isDigit)) return tokens[0].takeIf{it.length==width}
        val singleDigits=tokens.mapNotNull { t -> digits[t]?.toString() ?: t.takeIf { it.length==1 && it.all(Char::isDigit) } }
        if(singleDigits.size==tokens.size && singleDigits.size==width) return singleDigits.joinToString("")
        if(tokens.any { it.all(Char::isDigit) }) return null
        val value=PersianNumbers.parseFirst(tokens.joinToString(" ")) ?: return null
        return value.toString().takeIf { it.length==width }
    }
    fun plate(text:String):Plate? {
        val normalized=Digits.normalizeForMatch(text).lowercase()
        val tokens=Regex("[0-9]+|[\\p{L}]+|♿").findAll(normalized).map{it.value}.toList()
        for(i in tokens.indices) {
            val letter=letters[tokens[i]] ?: continue
            val leftEnd=if(tokens.getOrNull(i-1) in setOf("حرف","حروف")) i-1 else i
            var l=leftEnd-1
            while(l>=0 && isNumberToken(tokens[l])) l--
            val left=number(tokens.subList(l+1,leftEnd),2)
                ?: tokens.getOrNull(leftEnd-1)?.takeIf { it.length==2 && it.all(Char::isDigit) } ?: continue
            if(i+1>=tokens.size) continue
            var end=i+1
            while(end<tokens.size && isNumberToken(tokens[end])) end++
            val beforeIran=tokens.subList(i+1,end)
            val hasIran=end<tokens.size && tokens[end] in setOf("ایران","ايران")
            val serial:String?
            var region:String?=null
            if(beforeIran.firstOrNull()?.all(Char::isDigit)==true && beforeIran.first().length==3) {
                serial=beforeIran.first()
                if(beforeIran.size>1) region=number(beforeIran.drop(1),2) ?: continue
            } else {
                serial=number(beforeIran,3)
            }
            if(serial==null)continue
            if(hasIran) {
                if(region!=null)continue
                val regionStart=if(tokens.getOrNull(end+1) in setOf("شماره","کد")) end+2 else end+1
                var j=regionStart
                while(j<tokens.size && isNumberToken(tokens[j])) j++
                region=number(tokens.subList(regionStart,j),2) ?: continue
            }
            return Plate(left,letter,serial,region)
        }
        return null
    }
    private fun normalizedName(text:String):String {
        var v=Digits.normalizeForMatch(text).lowercase()
        v=v.replace(Regex("(?:تی\\s*یو\\s*فایو|تیو\\s*فایو|تیو\\s*پنج|تی\\s*یو\\s*پنج|تی\\s*یو\\s*5|تیو\\s*5|tu\\s*5)")," tu5 ")
        v=v.replace(Regex("\\bpeugeot\\b")," پژو ")
        return v
    }
    private fun tokens(text:String)=Regex("tu5|[\\p{L}]+|[0-9]+",RegexOption.IGNORE_CASE)
        .findAll(normalizedName(text)).map{it.value}.toSet()
    private val generic=setOf("جریمه","جریمهها","جریمههای","جرایم","خلافی","ماشین","ماشینم","خودرو","خودرویم","خودروی",
        "خودم","من","موتور","موتورم","پلاک","چقدره","چقده","چقدر","چنده","چند","است","هست","بگو","بده","ببین",
        "استعلام","مجموع","جمع","ایا","لطفا","برای","رو","را","های","الان","امروز","پژو","ایران")
    fun candidates(text:String, vehicles:List<VehicleEntity>):List<VehicleEntity> {
        val spokenPlate=plate(text)
        val normalized=Digits.normalizeForMatch(text)
        val hasPlateMarker="پلاک" in normalized || Regex("\\d{2}\\s*(?:سین|میم|شین|عین|قاف|لام|نون|گاف|کاف|صاد|الف|[بسمن])(?:\\s|\\d|$)").containsMatchIn(normalized)
        if(hasPlateMarker && spokenPlate==null) return emptyList()
        val plateMatches=if(spokenPlate==null) vehicles else vehicles.filter { v ->
            IranianPlateMatcher.extract(v.plate)?.let(spokenPlate::matches)==true
        }
        if(spokenPlate!=null && plateMatches.isEmpty()) return emptyList()
        val names=vehicles.associateWith { tokens(it.title)-generic }
        val commandTokens=tokens(text)-generic
        val modelVocabulary=names.values.flatten().toSet()+setOf("tu5","پارس","سمند","پراید","تیبا","ساینا","کوییک","دنا","تارا","رانا","شاهین","سورن","پژو206","پژو207")
        val mentioned=commandTokens.intersect(modelVocabulary)
        val named=if(mentioned.isEmpty()) plateMatches else plateMatches.filter { v -> names.getValue(v).containsAll(mentioned) }
        if(mentioned.isNotEmpty() || spokenPlate!=null) return named
        if("پژو" in tokens(text)) return named.filter { "پژو" in tokens(it.title) }
        val unknown=commandTokens.filter { it !in numberWords && !it.all(Char::isDigit) }
        if(unknown.isNotEmpty()) return emptyList()
        val own=listOf("خودم","ماشینم","خودرویم","خودروی من","ماشین من").any(Digits.normalizeForMatch(text)::contains)
        return if(own) named.filter { it.ownerId==null && (it.ownerName.isBlank() || Digits.normalizeForMatch(it.ownerName) in setOf("خودم","من")) } else named
    }
}
