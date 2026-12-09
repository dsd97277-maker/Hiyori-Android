package com.finance.timetable

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject

data class Course(val id:Long,val name:String,val teacher:String,val room:String,val day:Int,val start:Int,val end:Int,val from:Int,val to:Int,val parity:String="每周",val color:Int=0)

private val paper=Color(0xFFFFFBF5)
private val ink=Color(0xFF45464A)
private val colors=listOf(Color(0xFFF5DDE0),Color(0xFFDCEAF4),Color(0xFFE2EBDD),Color(0xFFF6EBCB),Color(0xFFE8E0F2),Color(0xFFDCECE8))

class MainActivity:ComponentActivity(){
 private val prefs by lazy { getSharedPreferences("finance_timetable",MODE_PRIVATE) }
 private var refresh by mutableIntStateOf(0)
 private val picker=registerForActivityResult(ActivityResultContracts.OpenDocument()){ u:Uri? -> if(u!=null) importCourses(u) }
 private fun load():List<Course> = runCatching {
  val a=JSONArray(prefs.getString("courses","[]"))
  (0 until a.length()).map { i -> val o=a.getJSONObject(i); Course(o.optLong("id"),o.optString("name"),o.optString("teacher"),o.optString("room"),o.optInt("day",1),o.optInt("start",1),o.optInt("end",2),o.optInt("from",1),o.optInt("to",18),o.optString("parity","每周"),o.optInt("color")) }
 }.getOrDefault(emptyList())
 private fun save(list:List<Course>){ val a=JSONArray(); list.forEach { c -> a.put(JSONObject().put("id",c.id).put("name",c.name).put("teacher",c.teacher).put("room",c.room).put("day",c.day).put("start",c.start).put("end",c.end).put("from",c.from).put("to",c.to).put("parity",c.parity).put("color",c.color)) }; prefs.edit().putString("courses",a.toString()).apply(); refresh++ }
 private fun importCourses(uri:Uri){
  val raw=runCatching { contentResolver.openInputStream(uri)?.bufferedReader()?.use{it.readText()} }.getOrNull()?:return
  val parsed=runCatching {
   if(raw.trim().startsWith("[")){ val a=JSONArray(raw); (0 until a.length()).map { i -> val o=a.getJSONObject(i); Course(System.nanoTime()+i,o.optString("name"),o.optString("teacher"),o.optString("room"),o.optInt("day",1),o.optInt("start",1),o.optInt("end",2),o.optInt("from",1),o.optInt("to",18),o.optString("parity","每周")) } }
   else { val rows=raw.trim().lines().filter{it.isNotBlank()}.map{it.split(Regex(",|\\t|;")).map{v->v.trim().trim('"')}}; val first=rows.first().map{it.lowercase()}; val header=first.any{it.contains("课程")||it.contains("name")}; val data=if(header) rows.drop(1) else rows
    fun idx(vararg keys:String)=first.indexOfFirst{h->keys.any{h.contains(it)}}
    val ni=if(header)idx("课程","name") else 0; val di=if(header)idx("星期","day") else 1; val si=if(header)idx("开始节","start") else 2; val ei=if(header)idx("结束节","end") else 3; val ri=if(header)idx("教室","地点","room") else 4; val ti=if(header)idx("教师","teacher") else 5; val fi=if(header)idx("开始周") else 6; val toi=if(header)idx("结束周") else 7; val pi=if(header)idx("单双周","parity") else 8
    data.mapNotNull { row ->
     fun field(index: Int, default: String = ""): String =
      if (index >= 0 && index < row.size) row[index] else default
     val courseName = field(ni)
     if (courseName.isBlank()) {
      null
     } else {
      Course(
       System.nanoTime(), courseName, field(ti), field(ri),
       field(di, "1").toIntOrNull() ?: 1,
       field(si, "1").toIntOrNull() ?: 1,
       field(ei, "2").toIntOrNull() ?: 2,
       field(fi, "1").toIntOrNull() ?: 1,
       field(toi, "18").toIntOrNull() ?: 18,
       field(pi, "每周")
      )
     }
    }
   }
  }.getOrDefault(emptyList())
  if(parsed.isNotEmpty()) save(load()+parsed)
 }
 override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState); setContent { MaterialTheme(colorScheme=lightColorScheme(primary=Color(0xFF8EA99A),background=paper,surface=Color.White)){ Screen() } } }
 @Composable private fun Screen(){
  var courses by remember { mutableStateOf(load()) }; var week by remember{mutableIntStateOf(1)}; var day by remember{mutableIntStateOf(1)}; var tab by remember{mutableIntStateOf(0)}; var add by remember{mutableStateOf(false)}
  LaunchedEffect(refresh){courses=load()}
  Scaffold(containerColor=paper,floatingActionButton={FloatingActionButton(onClick={add=true},containerColor=Color(0xFF8EA99A),contentColor=Color.White){Icon(Icons.Default.Add,null)}},bottomBar={NavigationBar(containerColor=Color.White){
   NavigationBarItem(tab==0,{tab=0},{Icon(Icons.Default.CalendarMonth,null)},label={Text("课表")})
   NavigationBarItem(tab==1,{tab=1},{Icon(Icons.Default.FileUpload,null)},label={Text("导入")})
   NavigationBarItem(tab==2,{tab=2},{Icon(Icons.Default.School,null)},label={Text("设置")})
  }}){ padding -> Column(Modifier.fillMaxSize().padding(padding).padding(horizontal=18.dp)){
   Spacer(Modifier.height(18.dp)); Text("财经课表",fontSize=28.sp,fontWeight=FontWeight.Bold,color=ink); Text("把每一周，安排得刚刚好。",fontSize=13.sp,color=Color.Gray); Spacer(Modifier.height(18.dp))
   when(tab){
    0->{ Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically){Text("第 $week 周",fontSize=19.sp,fontWeight=FontWeight.SemiBold,color=ink); Row{TextButton(onClick={if(week>1)week--}){Text("上一周")};TextButton(onClick={week++}){Text("下一周")}}}
     Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){(1..7).forEach{d->Column(Modifier.weight(1f).clickable{day=d}.background(if(day==d)Color(0xFFE2ECE5)else Color.Transparent,RoundedCornerShape(12.dp)).padding(vertical=9.dp),horizontalAlignment=Alignment.CenterHorizontally){Text(listOf("一","二","三","四","五","六","日")[d-1],color=ink);Text(if(day==d)"●" else "·",color=Color(0xFF8EA99A))}}}
     Spacer(Modifier.height(12.dp)); val today=courses.filter{it.day==day&&week in it.from..it.to&&(it.parity=="每周"||(it.parity=="单周"&&week%2==1)||(it.parity=="双周"&&week%2==0))}.sortedBy{it.start}
     Text("星期${listOf("一","二","三","四","五","六","日")[day-1]} · ${today.size} 门课程",fontSize=13.sp,color=Color.Gray); Spacer(Modifier.height(8.dp))
     if(today.isEmpty()) Column(Modifier.fillMaxWidth().padding(top=55.dp),horizontalAlignment=Alignment.CenterHorizontally){Text("🌿",fontSize=38.sp);Text("今天暂时没有课程",color=ink);Text("点击右下角 + 添加课程",color=Color.Gray,fontSize=12.sp)}
     else LazyColumn(verticalArrangement=Arrangement.spacedBy(10.dp)){items(today, key = { it.id }){c->Row(Modifier.fillMaxWidth().background(colors[c.color.mod(colors.size)],RoundedCornerShape(18.dp)).padding(14.dp),verticalAlignment=Alignment.CenterVertically){Column(Modifier.width(54.dp)){Text("${c.start}-${c.end}节",fontWeight=FontWeight.Bold,color=ink);Text("${c.from}-${c.to}周",fontSize=10.sp,color=Color.Gray)};Column(Modifier.weight(1f)){Text(c.name,fontWeight=FontWeight.SemiBold,color=ink,fontSize=16.sp);Text("${c.room.ifBlank{"地点待定"}} · ${c.teacher.ifBlank{"教师待定"}}",fontSize=12.sp,color=Color.DarkGray)};TextButton(onClick={courses=courses.filterNot{it.id==c.id};save(courses)}){Text("删除",color=Color(0xFF9B7777))}}}}
    }
    1->Column(verticalArrangement=Arrangement.spacedBy(12.dp)){Text("导入课程",fontSize=20.sp,fontWeight=FontWeight.SemiBold,color=ink);Text("从学校教务系统导出课程文件，再从手机选择导入。支持 CSV / JSON。",fontSize=13.sp,color=Color.Gray);Button(onClick={picker.launch(arrayOf("text/*","application/json","text/csv","application/vnd.ms-excel"))},colors=ButtonDefaults.buttonColors(containerColor=Color(0xFF8EA99A))){Icon(Icons.Default.FileUpload,null);Spacer(Modifier.width(8.dp));Text("选择课程文件")};Text("CSV 表头：课程名称,星期,开始节次,结束节次,教室,教师,开始周,结束周,单双周",fontSize=12.sp,color=Color.Gray);Text("各校教务系统格式不同。本版本不保存教务账号、不绕过登录或验证码；自动网页登录解析及图片 OCR 尚未实现。",fontSize=12.sp,color=Color(0xFF9A806E))}
    else->Column(verticalArrangement=Arrangement.spacedBy(12.dp)){Text("学期设置",fontSize=20.sp,fontWeight=FontWeight.SemiBold,color=ink);Text("当前教学周：第 $week 周",color=ink);Slider(week.toFloat(),{week=it.toInt().coerceIn(1,24)},valueRange=1f..24f,steps=22);Text("课程数据保存在本机 · 已保存 ${courses.size} 门课程",fontSize=12.sp,color=Color(0xFF6E8E7C))}
   }
  }}
  if(add) AddDialog({add=false}){c->save(load()+c.copy(id=System.currentTimeMillis()));add=false}
 }
 @Composable private fun AddDialog(close:()->Unit,saveCourse:(Course)->Unit){
  var name by remember{mutableStateOf("")};var teacher by remember{mutableStateOf("")};var room by remember{mutableStateOf("")};var day by remember{mutableStateOf("1")};var start by remember{mutableStateOf("1")};var end by remember{mutableStateOf("2")};var from by remember{mutableStateOf("1")};var to by remember{mutableStateOf("18")};var parity by remember{mutableStateOf("每周")}
  AlertDialog(onDismissRequest=close,title={Text("添加课程")},text={Column(verticalArrangement=Arrangement.spacedBy(5.dp)){
   OutlinedTextField(name,{name=it},label={Text("课程名称 *")},singleLine=true);OutlinedTextField(teacher,{teacher=it},label={Text("任课教师")},singleLine=true);OutlinedTextField(room,{room=it},label={Text("上课地点")},singleLine=true)
   Row(horizontalArrangement=Arrangement.spacedBy(5.dp)){NumberField(day,{day=it},"星期",Modifier.weight(1f));NumberField(start,{start=it},"开始节",Modifier.weight(1f));NumberField(end,{end=it},"结束节",Modifier.weight(1f))}
   Row(horizontalArrangement=Arrangement.spacedBy(5.dp)){NumberField(from,{from=it},"开始周",Modifier.weight(1f));NumberField(to,{to=it},"结束周",Modifier.weight(1f))}
   Row{listOf("每周","单周","双周").forEach{FilterChip(parity==it,{parity=it},{Text(it)},modifier=Modifier.padding(end=4.dp))}}
  }},confirmButton={TextButton(onClick={if(name.isNotBlank())saveCourse(Course(0,name.trim(),teacher.trim(),room.trim(),day.toIntOrNull()?.coerceIn(1,7)?:1,start.toIntOrNull()?.coerceAtLeast(1)?:1,end.toIntOrNull()?.coerceAtLeast(1)?:2,from.toIntOrNull()?.coerceAtLeast(1)?:1,to.toIntOrNull()?.coerceAtLeast(1)?:18,parity,(name.length+day.length)%colors.size))}){Text("保存")}},dismissButton={TextButton(onClick=close){Text("取消")}})
 }
 @Composable private fun NumberField(v:String,change:(String)->Unit,label:String,m:Modifier){OutlinedTextField(v,change,label={Text(label)},singleLine=true,keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number),modifier=m)}
}
