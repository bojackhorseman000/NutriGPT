package com.nutrigpt.app
import android.content.Context
import org.json.*
import java.time.LocalDate
import java.util.UUID
import kotlin.math.roundToInt

data class Meal(val id: String = UUID.randomUUID().toString(), val date: String = LocalDate.now().toString(), val name: String, val kcal: Double, val protein: Double, val carbs: Double, val fat: Double) {
    fun json() = JSONObject().put("id",id).put("date",date).put("name",name).put("kcal",kcal).put("protein",protein).put("carbs",carbs).put("fat",fat)
    companion object { fun from(o: JSONObject) = Meal(o.optString("id",UUID.randomUUID().toString()),o.optString("date",LocalDate.now().toString()),o.getString("name"),o.getDouble("kcal"),o.getDouble("protein"),o.getDouble("carbs"),o.getDouble("fat")) }
}
data class Profile(val age: Int=25,val height: Double=175.0,val weight: Double=75.0,val male: Boolean=true,val activity: Double=1.4,val target: Int=2200,val protein: Int=100) {
    val bmr get() = (10*weight+6.25*height-5*age+(if(male) 5 else -161)).roundToInt()
    val tdee get() = (bmr*activity).roundToInt()
    fun json() = JSONObject().put("age",age).put("height",height).put("weight",weight).put("male",male).put("activity",activity).put("target",target).put("protein",protein)
    companion object { fun from(o:JSONObject)=Profile(o.optInt("age",25),o.optDouble("height",175.0),o.optDouble("weight",75.0),o.optBoolean("male",true),o.optDouble("activity",1.4),o.optInt("target",2200),o.optInt("protein",100)) }
}
class Storage(c:Context) {
    private val p=c.getSharedPreferences("nutri_local",Context.MODE_PRIVATE)
    fun meals():List<Meal> = runCatching { val a=JSONArray(p.getString("meals","[]")); (0 until a.length()).map { Meal.from(a.getJSONObject(it)) } }.getOrDefault(emptyList())
    fun saveMeals(m:List<Meal>) { p.edit().putString("meals",JSONArray(m.map { it.json() }).toString()).apply() }
    fun profile()=runCatching{Profile.from(JSONObject(p.getString("profile","{}")!!))}.getOrDefault(Profile())
    fun saveProfile(v:Profile){p.edit().putString("profile",v.json().toString()).apply()}
    fun url()=p.getString("url","http://127.0.0.1:8765")!!
    fun saveUrl(v:String){p.edit().putString("url",v).apply()}
    fun clear(){p.edit().clear().apply()}
}
