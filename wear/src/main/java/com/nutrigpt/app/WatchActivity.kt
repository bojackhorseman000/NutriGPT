package com.nutrigpt.app
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.google.android.gms.wearable.*
import kotlinx.coroutines.tasks.await
import java.time.LocalDate
import java.text.DateFormat
import java.util.Date

class WatchActivity:ComponentActivity(),DataClient.OnDataChangedListener {
    private var summary by mutableStateOf<Summary?>(null)
    private var status by mutableStateOf("Telefon bekleniyor")
    data class Summary(val date:String,val kcal:Int,val target:Int,val protein:Int,val proteinTarget:Int,val updated:Long)
    private fun consume(item:DataItem){if(item.uri.path!="/nutri/daily")return;val d=DataMapItem.fromDataItem(item).dataMap;val s=Summary(d.getString("date")?:"",d.getInt("kcal"),d.getInt("target"),d.getInt("protein"),d.getInt("proteinTarget"),d.getLong("updated"));if(summary==null||s.updated>=summary!!.updated)summary=s}
    override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState);setContent{MaterialTheme(colorScheme=darkColorScheme(primary=Color(0xFF83E6AC),background=Color.Black)){Surface(Modifier.fillMaxSize()){Column(Modifier.fillMaxSize().padding(20.dp),verticalArrangement=Arrangement.Center,horizontalAlignment=Alignment.CenterHorizontally){Text("NUTRI GPT",color=MaterialTheme.colorScheme.primary);val s=summary;if(s==null||s.date!=LocalDate.now().toString()){Text(if(s==null)status else "Bugünün verisi yok");Text("Telefonu açıp eşitle")}else{Text("Kalan enerji");Text("${s.target-s.kcal}",style=MaterialTheme.typography.headlineLarge);Text("kcal");LinearProgressIndicator(progress={(s.kcal/s.target.coerceAtLeast(1).toFloat()).coerceIn(0f,1f)},modifier=Modifier.fillMaxWidth(0.7f));Text("P ${s.protein}/${s.proteinTarget} g");Text(DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(s.updated)),style=MaterialTheme.typography.labelSmall)}}}}}}
    override fun onResume(){super.onResume();val client=Wearable.getDataClient(this);client.addListener(this);client.dataItems.addOnSuccessListener{items->try{items.forEach{consume(it)}}finally{items.release()}}.addOnFailureListener{status="Eşitleme yok"}}
    override fun onPause(){Wearable.getDataClient(this).removeListener(this);super.onPause()}
    override fun onDataChanged(events:DataEventBuffer){events.forEach{if(it.type==DataEvent.TYPE_CHANGED)consume(it.dataItem)}}
}
