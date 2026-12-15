package com.nutrigpt.app

import android.os.Bundle
import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.util.Base64
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.PickVisualMediaRequest
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.health.connect.client.PermissionController
import com.google.android.gms.wearable.PutDataMapRequest
import com.google.android.gms.wearable.Wearable
import kotlinx.coroutines.*
import kotlinx.coroutines.tasks.await
import org.json.*
import java.time.LocalDate
import java.io.ByteArrayOutputStream
import kotlin.math.roundToInt

class MainActivity:ComponentActivity(){override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState);setContent{MaterialTheme(colorScheme=darkColorScheme(primary=Color(0xFF8BE0B1),background=Color(0xFF101814),surface=Color(0xFF19251E))){Surface(Modifier.fillMaxSize()){Nutri()}}}}}
class PrivacyActivity:ComponentActivity(){override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState);setContent{MaterialTheme{Column(Modifier.padding(24.dp).verticalScroll(rememberScrollState())){Text("NutriGPT • Gizlilik",style=MaterialTheme.typography.headlineSmall);Text("Health Connect izinleri adım, enerji, uyku, dinlenme nabzı, kilo ve yağ oranını okumak içindir. Kayıtlar cihazda saklanır. GPT isteği başlatırsan yalnızca seçtiğin veriler sunucu üzerinden OpenAI'ye gönderilir. İzinleri Health Connect'ten geri alabilir, yerel kayıtları Profil ekranından silebilirsin. Saat eşitlemesi kalori ve protein özetini eşleştirilmiş cihaza gönderir.");Button(onClick={finish()}){Text("Kapat")}}}}}}
private fun Double.pretty()=if(isFinite()) roundToInt().toString() else "—"
private fun Double?.display(unit:String)=this?.let{"${it.pretty()} $unit"}?:"Veri yok"
private suspend fun publish(c:Context,date:String,kcal:Int,target:Int,protein:Int,proteinTarget:Int){
    val req=PutDataMapRequest.create("/nutri/daily").apply{dataMap.putString("date",date);dataMap.putInt("kcal",kcal);dataMap.putInt("target",target);dataMap.putInt("protein",protein);dataMap.putInt("proteinTarget",proteinTarget);dataMap.putLong("updated",System.currentTimeMillis())}.asPutDataRequest().setUrgent()
    Wearable.getDataClient(c).putDataItem(req).await()
}
private suspend fun encodePhoto(c:Context,uri:Uri):String=withContext(Dispatchers.IO){
    val bmp=ImageDecoder.decodeBitmap(ImageDecoder.createSource(c.contentResolver,uri)){decoder,info,_->val ratio=minOf(1.0,1024.0/maxOf(info.size.width,info.size.height));decoder.setTargetSize(maxOf(1,(info.size.width*ratio).toInt()),maxOf(1,(info.size.height*ratio).toInt()))}
    val out=ByteArrayOutputStream();bmp.compress(Bitmap.CompressFormat.JPEG,82,out);bmp.recycle();Base64.encodeToString(out.toByteArray(),Base64.NO_WRAP)
}
@OptIn(ExperimentalMaterial3Api::class)
@Composable fun Nutri(){
    val c=LocalContext.current;val storage=remember{Storage(c)};val scope=rememberCoroutineScope()
    var meals by remember{mutableStateOf(storage.meals())};var profile by remember{mutableStateOf(storage.profile())};var tab by remember{mutableIntStateOf(0)}
    var date by remember{mutableStateOf(LocalDate.now())};val today=LocalDate.now();val dayMeals=meals.filter{it.date==date.toString()}
    val kcal=dayMeals.sumOf{it.kcal};val protein=dayMeals.sumOf{it.protein};val carbs=dayMeals.sumOf{it.carbs};val fat=dayMeals.sumOf{it.fat}
    var health by remember{mutableStateOf(HealthDay())};var healthStatus by remember{mutableStateOf("Henüz eşitlenmedi")};var healthBusy by remember{mutableStateOf(false)}
    var watchStatus by remember{mutableStateOf("Henüz gönderilmedi")};var url by remember{mutableStateOf(storage.url())};var token by remember{mutableStateOf("")};var shareHealth by remember{mutableStateOf(false)}
    var editingMeal by remember{mutableStateOf<Meal?>(null)};var coachText by remember{mutableStateOf("")};var coachNote by remember{mutableStateOf("")};var coachError by remember{mutableStateOf("")};var coachUsage by remember{mutableStateOf("")}
    var text by remember{mutableStateOf("")};var photo by remember{mutableStateOf<Uri?>(null)};var pending by remember{mutableStateOf<Meal?>(null)};var note by remember{mutableStateOf("")};var usage by remember{mutableStateOf("")};var busy by remember{mutableStateOf(false)};var error by remember{mutableStateOf("")};var clearConfirm by remember{mutableStateOf(false)}
    fun sync(){if(healthBusy)return;scope.launch{healthBusy=true;try{health=HealthDay();health=Health.read(c);healthStatus="Son okuma: ${java.time.LocalTime.now().withSecond(0).withNano(0)}"}catch(e:Exception){healthStatus="Okuma başarısız. İzinleri ve Samsung Health eşitlemesini kontrol et."}finally{healthBusy=false}}}
    val perm=rememberLauncherForActivityResult(PermissionController.createRequestPermissionResultContract()){sync()}
    val photoPicker=rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()){photo=it;pending=null;note="";usage=""}
    fun add(m:Meal){meals=meals+m;storage.saveMeals(meals);pending=null;date=LocalDate.parse(m.date);tab=0}
    fun updateMeal(m:Meal){meals=meals.map{if(it.id==m.id)m else it};storage.saveMeals(meals);editingMeal=null}
    fun call(mode:String){if(busy)return;val requestedDate=date;val input=if(mode=="coach")coachText else text;val image=photo;val includeHealth=shareHealth;val summary=JSONObject().put("date",date.toString()).put("meals",JSONArray(dayMeals.map{it.json()})).put("target",profile.target).put("protein_target",profile.protein);if(includeHealth && health.date==date.toString())summary.put("health",health.json());scope.launch{busy=true;if(mode=="meal"){error="";pending=null;note="";usage=""}else{coachError="";coachNote="";coachUsage=""};try{val body=JSONObject().put("mode",mode).put("text",input);if(mode=="coach")body.put("summary",summary);if(mode=="meal" && image!=null)body.put("image",encodePhoto(c,image));val r=Api.request(url,token,body);val u=r.optJSONObject("usage");val requestUsage=u?.let{"Bu istek: ${it.optInt("input_tokens")} giriş / ${it.optInt("output_tokens")} çıkış tokenı"}?:"";if(mode=="meal"){usage=requestUsage;pending=Meal.from(r.getJSONObject("meal").put("date",requestedDate.toString()));note=r.optString("note")}else{coachUsage=requestUsage;coachNote=r.getString("answer")}}catch(e:Exception){if(mode=="meal")error=e.message?:"İstek başarısız" else coachError=e.message?:"İstek başarısız"}finally{busy=false}}}
    LaunchedEffect(meals,profile,today){val m=meals.filter{it.date==today.toString()};watchStatus=try{publish(c,today.toString(),m.sumOf{it.kcal}.roundToInt(),profile.target,m.sumOf{it.protein}.roundToInt(),profile.protein);"Özet kuyruğa alındı"}catch(e:Exception){"Saat eşitlemesi kullanılamıyor"}}
    LaunchedEffect(Unit){if(Health.available(c))sync()}
    Scaffold(contentWindowInsets=WindowInsets.safeDrawing, bottomBar={NavigationBar{listOf("Bugün","Öğün","GPT","Profil").forEachIndexed{i,s->NavigationBarItem(selected=tab==i,onClick={tab=i},icon={Text(listOf("◉","＋","✦","⚙")[i])},label={Text(s)})}}}){pad->
        Column(Modifier.padding(pad).fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp),verticalArrangement=Arrangement.spacedBy(12.dp)){
            Text("NUTRI / GPT",color=MaterialTheme.colorScheme.primary,fontWeight=FontWeight.Bold,style=MaterialTheme.typography.labelLarge)
            when(tab){
                0->{Text("Beslenme günlüğü",style=MaterialTheme.typography.headlineMedium);Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically){TextButton({date=date.minusDays(1)}){Text("‹ Önceki")};Text(date.toString());TextButton({if(date<today)date=date.plusDays(1)},enabled=date<today){Text("Sonraki ›")}}
                    Panel{Text("Alınan enerji");Text("${kcal.pretty()} / ${profile.target} kcal",style=MaterialTheme.typography.headlineMedium);LinearProgressIndicator(progress={(kcal/profile.target).toFloat().coerceIn(0f,1f)},modifier=Modifier.fillMaxWidth());Text("Hedefe kalan: ${(profile.target-kcal).pretty()} kcal");Text("Protein ${protein.pretty()} / ${profile.protein} g  •  KH ${carbs.pretty()} g  •  Yağ ${fat.pretty()} g")}
                    if(date==today){Panel{Text("Samsung Health / Health Connect",fontWeight=FontWeight.Bold);Text(healthStatus);Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){Button(onClick={if(Health.available(c))perm.launch(Health.permissions) else healthStatus="Health Connect yok veya güncelleme gerekiyor"}){Text("İzin ver")};OutlinedButton(onClick={if(Health.available(c))sync() else healthStatus="Health Connect kullanılamıyor"},enabled=!healthBusy){Text("Yenile")}}
                        Text("Adım: ${health.steps?:"Veri yok"}\nAktif enerji: ${health.active.display("kcal")}\nToplam harcama (şimdiye dek): ${health.total.display("kcal")}");Text("Uyku (dün 18.00 sonrası): ${health.sleep?.let{"$it dk"}?:"Veri yok"}\nDinlenme nabzı: ${health.pulse?.let{"$it bpm"}?:"Veri yok"}\nSon kilo: ${health.weight.display("kg")}\nSon yağ oranı: ${health.fat.display("%")}");health.total?.let{Text("Şu ana kadarki tahmini enerji farkı: ${(kcal-it).pretty()} kcal")};Text("Saat: $watchStatus",style=MaterialTheme.typography.bodySmall)}}
                    Text("Öğünler",style=MaterialTheme.typography.titleLarge);if(dayMeals.isEmpty())Text("Bu tarihte kayıt yok.");dayMeals.forEach{m->Panel{Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){Text(m.name,Modifier.weight(1f),fontWeight=FontWeight.Bold);Text("${m.kcal.pretty()} kcal")};Text("P ${m.protein.pretty()} g · KH ${m.carbs.pretty()} g · Y ${m.fat.pretty()} g");Row{TextButton({editingMeal=m},enabled=!busy){Text("Düzenle")};TextButton({meals=meals.filterNot{it.id==m.id};storage.saveMeals(meals)},enabled=!busy){Text("Sil")}}}};Button({tab=1},Modifier.fillMaxWidth()){Text("Öğün ekle")}}
                1->{Text("Öğün kaydı",style=MaterialTheme.typography.headlineMedium);Text("Kayıt tarihi: ${pending?.date?:date}");OutlinedTextField(text,{text=it;pending=null;note="";usage=""},enabled=!busy,label={Text("Yemek ve porsiyon")},placeholder={Text("200 g tavuk, 100 g pilav")},modifier=Modifier.fillMaxWidth());OutlinedButton({photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))},enabled=!busy){Text(if(photo==null)"Fotoğraf seç" else "Fotoğraf seçildi • değiştir")};if(photo!=null)TextButton({photo=null;pending=null;note="";usage=""},enabled=!busy){Text("Fotoğrafı kaldır")};Text("GPT'ye gönderilen öğün ve fotoğraf tahminidir. Sonucu kaydetmeden önce düzenle.",style=MaterialTheme.typography.bodySmall);Button({call("meal")},enabled=!busy&&(text.isNotBlank()||photo!=null)){Text(if(busy)"Analiz ediliyor…" else "GPT ile tahmin et")};if(error.isNotBlank())Text(error,color=MaterialTheme.colorScheme.error);if(note.isNotBlank())Text(note);if(usage.isNotBlank())Text(usage,style=MaterialTheme.typography.bodySmall);key(pending,text,date){MealEditor(pending?:Meal(date=date.toString(),name=text,kcal=0.0,protein=0.0,carbs=0.0,fat=0.0),onSave={add(it);text="";photo=null;note="";usage=""},enabled=!busy)}}
                2->{Text("GPT beslenme koçu",style=MaterialTheme.typography.headlineMedium);Text("Seçili gün: $date. Öğünlerin ve hedeflerin API'ye gönderilir.");Row(verticalAlignment=Alignment.CenterVertically){Checkbox(shareHealth,{shareHealth=it});Text("Okunan sağlık özetini de gönder")};OutlinedTextField(coachText,{coachText=it},enabled=!busy,label={Text("Sorun (isteğe bağlı)")},modifier=Modifier.fillMaxWidth());Button({call("coach")},enabled=!busy){Text(if(busy)"Analiz ediliyor…" else "Günü değerlendir")};if(coachError.isNotBlank())Text(coachError,color=MaterialTheme.colorScheme.error);if(coachNote.isNotBlank())Panel{Text(coachNote)};Text(coachUsage,style=MaterialTheme.typography.bodySmall);Text("Tıbbi tanı veya tedavi değildir. Saat ve besin değerleri tahmin içerebilir.")}
                3->{Text("Profil ve bağlantılar",style=MaterialTheme.typography.headlineMedium);Text("İlk değerler örnektir. Kendi hedeflerini gir.");ProfileEditor(profile){profile=it;storage.saveProfile(it)};Panel{Text("GPT sunucusu",fontWeight=FontWeight.Bold);OutlinedTextField(url,{url=it},label={Text("Sunucu adresi")},modifier=Modifier.fillMaxWidth());OutlinedTextField(token,{token=it},label={Text("Sunucu erişim kodu")},visualTransformation=PasswordVisualTransformation(),modifier=Modifier.fillMaxWidth());Text("Erişim kodu bu oturumda tutulur. OpenAI anahtarı yalnızca sunucuda.",style=MaterialTheme.typography.bodySmall);Button({storage.saveUrl(url)}){Text("Adresi kaydet")}};OutlinedButton({clearConfirm=true},enabled=!busy){Text("Yerel verileri sil")}}
            }
        }
    }
    editingMeal?.let{meal->AlertDialog(onDismissRequest={editingMeal=null},title={Text("Öğünü düzenle • ${meal.date}")},text={Column(Modifier.heightIn(max=520.dp).verticalScroll(rememberScrollState())){key(meal.id){MealEditor(meal,onSave={updateMeal(it)})}}},confirmButton={},dismissButton={TextButton({editingMeal=null}){Text("Vazgeç")}})}
    if(clearConfirm)AlertDialog(onDismissRequest={clearConfirm=false},title={Text("Yerel kayıtlar silinsin mi?")},text={Text("Öğünler, profil ve sunucu adresi silinir; Samsung Health veya OpenAI verileri etkilenmez.")},confirmButton={TextButton({storage.clear();meals=emptyList();profile=Profile();url=storage.url();token="";health=HealthDay();shareHealth=false;editingMeal=null;pending=null;text="";photo=null;note="";usage="";error="";coachText="";coachNote="";coachError="";coachUsage="";clearConfirm=false}){Text("Sil")}},dismissButton={TextButton({clearConfirm=false}){Text("Vazgeç")}})
}
@Composable fun Panel(content:@Composable ColumnScope.()->Unit){Card(Modifier.fillMaxWidth()){Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp),content=content)}}
@Composable fun Num(value:String,change:(String)->Unit,label:String){OutlinedTextField(value,change,label={Text(label)},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal),modifier=Modifier.fillMaxWidth(),singleLine=true)}
private fun String.num()=replace(',','.').toDoubleOrNull()?.takeIf{it.isFinite()}
@Composable fun MealEditor(m:Meal,onSave:(Meal)->Unit,enabled:Boolean=true){var name by remember{mutableStateOf(m.name)};var kcal by remember{mutableStateOf(m.kcal.toString())};var p by remember{mutableStateOf(m.protein.toString())};var c by remember{mutableStateOf(m.carbs.toString())};var f by remember{mutableStateOf(m.fat.toString())};val nums=listOf(kcal,p,c,f).map{it.num()};Panel{Text("Düzenle / manuel kayıt",fontWeight=FontWeight.Bold);OutlinedTextField(name,{name=it},label={Text("Öğün adı")},modifier=Modifier.fillMaxWidth());Num(kcal,{kcal=it},"Enerji (kcal)");Num(p,{p=it},"Protein (g)");Num(c,{c=it},"Karbonhidrat (g)");Num(f,{f=it},"Yağ (g)");Button({onSave(m.copy(name=name.trim(),kcal=nums[0]!!,protein=nums[1]!!,carbs=nums[2]!!,fat=nums[3]!!))},enabled=enabled&&name.isNotBlank()&&nums.all{it!=null&&it>=0&&it<=20000}){Text("Günlüğe kaydet")}}}
@Composable fun ProfileEditor(p:Profile,save:(Profile)->Unit){var age by remember(p){mutableStateOf(p.age.toString())};var h by remember(p){mutableStateOf(p.height.toString())};var w by remember(p){mutableStateOf(p.weight.toString())};var male by remember(p){mutableStateOf(p.male)};var act by remember(p){mutableStateOf(p.activity.toString())};var target by remember(p){mutableStateOf(p.target.toString())};var protein by remember(p){mutableStateOf(p.protein.toString())};val a=age.toIntOrNull();val hh=h.num();val ww=w.num();val aa=act.num();val t=target.toIntOrNull();val pp=protein.toIntOrNull();val valid=a!=null&&a in 18..100&&hh!=null&&hh in 100.0..250.0&&ww!=null&&ww in 30.0..350.0&&aa!=null&&aa in 1.0..2.5&&t!=null&&t in 1000..10000&&pp!=null&&pp in 1..500;Panel{Text("BMR ${p.bmr} kcal · Tahmini TDEE ${p.tdee} kcal");Num(age,{age=it},"Yaş (18+)");Num(h,{h=it},"Boy (cm)");Num(w,{w=it},"Kilo (kg)");Row(verticalAlignment=Alignment.CenterVertically){RadioButton(male,{male=true});Text("Erkek");RadioButton(!male,{male=false});Text("Kadın")};Num(act,{act=it},"Aktivite çarpanı (1,2–1,9)");Num(target,{target=it},"Günlük enerji hedefi");Num(protein,{protein=it},"Protein hedefi (g)");Button({save(Profile(a!!,hh!!,ww!!,male,aa!!,t!!,pp!!))},enabled=valid){Text("Profili kaydet")}}}
