package com.hiyori.diary

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter

private val Paper = Color(0xFFF6F4EE)
private val Ink = Color(0xFF222523)
private val Muted = Color(0xFF858B86)
private val Line = Color(0xFFE2DED3)
private val Matcha = Color(0xFF3C6E52)
private val Indigo = Color(0xFF335C75)
private val Expense = Color(0xFFC84B31)
private val Income = Color(0xFF2E7D4F)
private val BuyTags = listOf("鸡蛋","西红柿","青菜","猪肉","葱姜蒜","豆腐","牛奶","水果","大米","食用油")
private val LifeTags = listOf("交水电费","取快递","量血压","收衣服","倒垃圾","给孩子回电话")
private val ExpenseCats = listOf("买菜餐饮","日用百货","交通出行","医疗健康","水电燃气","人情往来","购物服饰","其他支出")
private val IncomeCats = listOf("退休工资","子女补贴","红包礼金","理财收益","退款返现","其他收入")

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val dao = DiaryDatabase.get(this).dao()
        setContent {
            MaterialTheme(colorScheme = lightColorScheme(primary = Matcha, background = Paper, surface = Color.White, onBackground = Ink, onSurface = Ink)) {
                HiyoriApp(dao) { csv -> lifecycleScope.launch { /* file is written by the document picker callback */ } }
            }
        }
    }
}

@Composable
private fun HiyoriApp(dao: DiaryDao, unused: (String) -> Unit) {
    val context = LocalContext.current
    val memos by dao.memos().collectAsStateWithLifecycle(initialValue = emptyList())
    val txs by dao.transactions().collectAsStateWithLifecycle(initialValue = emptyList())
    val scope = rememberCoroutineScope()
    var page by remember { mutableStateOf("memo") }
    var memoCategory by remember { mutableStateOf("买菜") }
    var memoFilter by remember { mutableStateOf("全部") }
    var memoText by remember { mutableStateOf("") }
    var txDialog by remember { mutableStateOf(false) }
    var txType by remember { mutableStateOf("支出") }
    var txCategory by remember { mutableStateOf(ExpenseCats.first()) }
    var txAmount by remember { mutableStateOf("") }
    var txNote by remember { mutableStateOf("") }
    var txDate by remember { mutableStateOf(LocalDate.now().toString()) }
    var month by remember { mutableStateOf(YearMonth.now()) }
    var txFilter by remember { mutableStateOf("全部") }
    var search by remember { mutableStateOf("") }
    val csvLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) {
            val rows = buildString {
                append("日期,类型,分类,金额,备注\n")
                txs.forEach { t ->
                    val note = t.note.replace("\"", "\"\"")
                    append("${t.date},${t.type},${t.category},${"%.2f".format(java.util.Locale.US, t.amount)},\"$note\"\n")
                }
            }
            context.contentResolver.openOutputStream(uri)?.use { it.write(byteArrayOf(0xEF.toByte(),0xBB.toByte(),0xBF.toByte())); it.write(rows.toByteArray(Charsets.UTF_8)) }
        }
    }

    Column(Modifier.fillMaxSize().background(Paper).statusBarsPadding().navigationBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(40.dp).background(Ink, RoundedCornerShape(13.dp)), contentAlignment = Alignment.Center) { Text("和", color = Paper, fontWeight = FontWeight.Bold, fontSize = 19.sp) }
                Spacer(Modifier.width(10.dp))
                Column {
                    Text("日和手账", fontSize = 21.sp, fontWeight = FontWeight.Bold, color = Ink)
                    Text("买菜备忘 · 家庭记账", fontSize = 12.sp, color = Muted)
                }
            }
            Text(LocalDate.now().format(DateTimeFormatter.ofPattern("M月d日 E", java.util.Locale.CHINA)), color = Muted, fontSize = 13.sp)
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            HeaderTab("买菜备忘", "待办 ${memos.count { !it.done }} 项", page == "memo", Matcha, Modifier.weight(1f)) { page = "memo" }
            HeaderTab("家庭记账", "收支明细", page == "ledger", Indigo, Modifier.weight(1f)) { page = "ledger" }
        }
        if (page == "memo") {
            Column(Modifier.weight(1f).padding(horizontal = 16.dp).padding(top = 12.dp)) {
                Surface(shape = RoundedCornerShape(20.dp), color = Color.White, border = androidx.compose.foundation.BorderStroke(1.dp, Line)) {
                    Column(Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text("记下要买或要办的事", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                SmallPill("买菜", memoCategory == "买菜", Matcha) { memoCategory = "买菜" }
                                SmallPill("生活", memoCategory == "生活", Matcha) { memoCategory = "生活" }
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(value = memoText, onValueChange = { memoText = it }, modifier = Modifier.weight(1f), placeholder = { Text("输入菜名或事项…") }, singleLine = true, shape = RoundedCornerShape(13.dp))
                            Spacer(Modifier.width(8.dp))
                            Button(onClick = { if (memoText.isNotBlank()) { scope.launch { dao.addMemo(MemoEntity(title = memoText.trim(), category = memoCategory)) }; memoText = "" } }, shape = RoundedCornerShape(13.dp), colors = ButtonDefaults.buttonColors(containerColor = Matcha), contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)) { Text("添加") }
                        }
                        Spacer(Modifier.height(12.dp))
                        Text("常用事项 · 点击快速添加", fontSize = 12.sp, color = Muted)
                        Spacer(Modifier.height(8.dp))
                        FlowTags(if (memoCategory == "买菜") BuyTags else LifeTags, Matcha) { tag -> scope.launch { dao.addMemo(MemoEntity(title = tag, category = memoCategory)) } }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    listOf("全部","买菜","生活").forEach { SmallPill(if (it == "全部") "全部事项" else if (it == "生活") "生活备忘" else "只看买菜", memoFilter == it, Matcha) { memoFilter = it } }
                }
                Spacer(Modifier.height(8.dp))
                val visible = memos.filter { memoFilter == "全部" || it.category == memoFilter }
                if (visible.isEmpty()) EmptyNote("还没有事项，添加一条试试")
                else LazyColumn(verticalArrangement = Arrangement.spacedBy(7.dp), modifier = Modifier.weight(1f)) {
                    items(visible, key = { it.id }) { item ->
                        Surface(color = Color.White, shape = RoundedCornerShape(14.dp), border = androidx.compose.foundation.BorderStroke(1.dp, Line)) {
                            Row(Modifier.fillMaxWidth().padding(horizontal = 13.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(checked = item.done, onCheckedChange = { checked -> scope.launch { dao.updateMemo(item.copy(done = checked)) } }, colors = CheckboxDefaults.colors(checkedColor = Matcha))
                                Column(Modifier.weight(1f)) {
                                    Text(item.title, fontWeight = FontWeight.SemiBold, color = if (item.done) Muted else Ink)
                                    Text(item.category, color = Muted, fontSize = 12.sp)
                                }
                                IconButton(onClick = { scope.launch { dao.deleteMemo(item.id) } }) { Icon(Icons.Default.Delete, "删除", tint = Muted) }
                            }
                        }
                    }
                    item { if (memos.any { it.done }) TextButton(onClick = { scope.launch { dao.clearDone() } }, modifier = Modifier.fillMaxWidth()) { Text("清理已买完 / 已办好", color = Matcha) } }
                }
            }
        } else {
            Column(Modifier.weight(1f).padding(horizontal = 16.dp).padding(top = 12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    Button(onClick = { txType = "支出"; txCategory = ExpenseCats.first(); txAmount = ""; txNote = ""; txDate = LocalDate.now().toString(); txDialog = true }, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = Indigo), shape = RoundedCornerShape(14.dp)) { Icon(Icons.Default.Add, null); Spacer(Modifier.width(5.dp)); Text("记一笔收支") }
                    OutlinedButton(onClick = { csvLauncher.launch("日和手账备份_${LocalDate.now()}.csv") }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) { Text("导出 CSV") }
                }
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    IconButton(onClick = { month = month.minusMonths(1) }) { Icon(Icons.Default.ArrowBack, null) }
                    Text("${month.year}年${month.monthValue}月", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    IconButton(onClick = { month = month.plusMonths(1) }) { Icon(Icons.Default.ArrowForward, null) }
                }
                val monthTx = txs.filter { it.date.startsWith(month.toString()) }
                val inc = monthTx.filter { it.type == "收入" }.sumOf { it.amount }
                val exp = monthTx.filter { it.type == "支出" }.sumOf { it.amount }
                Surface(color = Color.White, shape = RoundedCornerShape(18.dp), border = androidx.compose.foundation.BorderStroke(1.dp, Line)) {
                    Column(Modifier.padding(15.dp)) {
                        Text("本月结余", color = Muted, fontSize = 13.sp)
                        Text("¥${"%.2f".format(java.util.Locale.CHINA, inc-exp)}", fontSize = 27.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(12.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Metric("收入", inc, Income); Metric("支出", exp, Expense); Metric("今日支出", txs.filter { it.type == "支出" && it.date == LocalDate.now().toString() }.sumOf { it.amount }, Expense)
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(value = search, onValueChange = { search = it }, modifier = Modifier.fillMaxWidth(), placeholder = { Text("搜索分类或备注，例如：买菜、工资") }, singleLine = true, shape = RoundedCornerShape(13.dp))
                Spacer(Modifier.height(7.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) { listOf("全部","支出","收入").forEach { SmallPill(it, txFilter == it, Indigo) { txFilter = it } } }
                Spacer(Modifier.height(6.dp))
                val filtered = txs.filter { it.date.startsWith(month.toString()) && (txFilter == "全部" || it.type == txFilter) && (search.isBlank() || it.category.contains(search.trim(), true) || it.note.contains(search.trim(), true)) }
                Text(if (search.isNotBlank()) "搜索结果（${filtered.size}笔）" else "${month.monthValue}月账单（${filtered.size}笔）", fontWeight = FontWeight.Bold, modifier = Modifier.padding(vertical = 5.dp))
                if (filtered.isEmpty()) EmptyNote("暂无账单记录，点击上方按钮开始记账")
                else LazyColumn(verticalArrangement = Arrangement.spacedBy(7.dp), modifier = Modifier.weight(1f)) {
                    items(filtered, key = { it.id }) { t ->
                        Surface(color = Color.White, shape = RoundedCornerShape(13.dp), border = androidx.compose.foundation.BorderStroke(1.dp, Line)) {
                            Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.background(if (t.type == "支出") Expense.copy(alpha=.10f) else Income.copy(alpha=.10f), RoundedCornerShape(10.dp)).padding(horizontal = 9.dp, vertical = 7.dp)) { Text(t.category, color = if (t.type == "支出") Expense else Income, fontSize = 12.sp) }
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) { Text(t.note.ifBlank { t.category }, fontWeight = FontWeight.SemiBold); Text(t.date, fontSize = 12.sp, color = Muted) }
                                Text("${if (t.type == "支出") "-" else "+"}¥${"%.2f".format(java.util.Locale.CHINA,t.amount)}", color = if (t.type == "支出") Expense else Income, fontWeight = FontWeight.Bold)
                                IconButton(onClick = { scope.launch { dao.deleteTx(t.id) } }) { Icon(Icons.Default.Delete, null, tint = Muted) }
                            }
                        }
                    }
                }
            }
        }
    }

    if (txDialog) {
        AlertDialog(onDismissRequest = { txDialog = false }, title = { Text("记一笔收支", fontWeight = FontWeight.Bold) }, text = {
            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { SmallPill("支出", txType == "支出", Expense) { txType = "支出"; txCategory = ExpenseCats.first() }; SmallPill("收入", txType == "收入", Income) { txType = "收入"; txCategory = IncomeCats.first() } }
                OutlinedTextField(value = txAmount, onValueChange = { txAmount = it.filter { c -> c.isDigit() || c == '.' }.take(12) }, label = { Text("金额（元）") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                Text("选择分类", color = Muted, fontSize = 12.sp)
                FlowTags(if (txType == "支出") ExpenseCats else IncomeCats, Indigo) { txCategory = it }
                OutlinedTextField(value = txDate, onValueChange = { txDate = it }, label = { Text("日期 YYYY-MM-DD") }, singleLine = true)
                OutlinedTextField(value = txNote, onValueChange = { txNote = it }, label = { Text("备注（可不填）") }, singleLine = true)
            }
        }, confirmButton = { TextButton(onClick = {
            val amount = txAmount.toDoubleOrNull()
            if (amount != null && amount > 0 && runCatching { LocalDate.parse(txDate) }.isSuccess) {
                scope.launch { dao.addTx(TxEntity(type = txType, category = txCategory, amount = amount, date = txDate, note = txNote.trim())) }
                txDialog = false
            }
        }) { Text("保存") } }, dismissButton = { TextButton(onClick = { txDialog = false }) { Text("取消") } })
    }
}

@Composable private fun HeaderTab(title: String, sub: String, active: Boolean, accent: Color, modifier: Modifier, onClick: () -> Unit) {
    Surface(modifier.height(76.dp).clickable(onClick = onClick), shape = RoundedCornerShape(18.dp), color = if (active) accent else Color.White, border = androidx.compose.foundation.BorderStroke(1.5.dp, if (active) accent else Line)) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) { Text(title, color = if (active) Color.White else Ink, fontSize = 18.sp, fontWeight = FontWeight.Bold); Text(sub, color = if (active) Color.White.copy(alpha=.9f) else Muted, fontSize = 12.sp) }
    }
}
@Composable private fun SmallPill(text: String, active: Boolean, accent: Color, onClick: () -> Unit) {
    Surface(modifier = Modifier.clickable(onClick = onClick), color = if (active) accent.copy(alpha=.13f) else Color.White, shape = RoundedCornerShape(50), border = androidx.compose.foundation.BorderStroke(1.dp, if (active) accent else Line)) { Text(text, modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), color = if (active) accent else Muted, fontSize = 13.sp, fontWeight = FontWeight.SemiBold) }
}
@Composable private fun FlowTags(tags: List<String>, accent: Color, onClick: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        tags.chunked(3).forEach { line -> Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) { line.forEach { tag -> SmallPill("+ $tag", false, accent) { onClick(tag) } } } }
    }
}
@Composable private fun Metric(label: String, amount: Double, color: Color) { Column { Text(label, color = Muted, fontSize = 12.sp); Text("¥${"%.2f".format(java.util.Locale.CHINA,amount)}", color = color, fontWeight = FontWeight.Bold, fontSize = 15.sp) } }
@Composable private fun EmptyNote(text: String) { Box(Modifier.fillMaxWidth().padding(vertical = 24.dp), contentAlignment = Alignment.Center) { Text(text, color = Muted, fontSize = 14.sp) } }
