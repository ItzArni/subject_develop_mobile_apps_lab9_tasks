package ru.kemsu.mobile.lab9.tasks

import android.os.Bundle
import androidx.core.view.WindowCompat
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import java.time.LocalDate
import java.time.format.DateTimeFormatter

class MainActivity : ComponentActivity() {
 override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState)
  WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars = true
  val app=application as TasksApplication
  setContent { MaterialTheme { val model: TasksViewModel=viewModel(factory=object: ViewModelProvider.Factory {
   override fun <T: ViewModel> create(modelClass: Class<T>): T { @Suppress("UNCHECKED_CAST") return TasksViewModel(app.tasks,app.preferences) as T }
  }); TasksApp(model) } }
 }
}
private fun date(day: Long) = LocalDate.ofEpochDay(day).format(DateTimeFormatter.ofPattern("dd.MM.yyyy"))
private fun time(minute: Int) = "%02d:%02d".format(minute/60,minute%60)
@Composable
fun TasksApp(model: TasksViewModel) {
 val state by model.state.collectAsStateWithLifecycle(); val busy by model.busy.collectAsStateWithLifecycle(); val error by model.error.collectAsStateWithLifecycle()
 var route by rememberSaveable { mutableStateOf("list") }; var selectedId by rememberSaveable { mutableStateOf(0L) }
 var allDays by rememberSaveable { mutableStateOf(false) }; var calendar by rememberSaveable { mutableStateOf(false) }
 var deleting by remember { mutableStateOf(false) }
 BackHandler(enabled=route!="list") { if(!busy) route="list" }
 val selected=state.tasks.find { it.id==selectedId }
 val day=state.preferences.day
 Scaffold(topBar={ TopAppBar(title={ Text(when(route){"edit" -> if(selectedId==0L) "Новая задача" else "Редактирование"; "detail" -> "Детали задачи"; else -> "Tasks"}) }, navigationIcon={ if(route!="list") IconButton(onClick={route="list"},enabled=!busy){ Icon(Icons.Default.ArrowBack,"Назад") } }) }, floatingActionButton={ if(route=="list" && state.loaded) FloatingActionButton(onClick={selectedId=0;route="edit"},modifier=Modifier.testTag("addTask")){Icon(Icons.Default.Add,"Создать задачу")} }) { padding ->
 Column(Modifier.padding(padding).padding(horizontal=16.dp).fillMaxSize()) {
  if(error!=null) Text(error!!, color=MaterialTheme.colorScheme.error)
  if(!state.loaded) CircularProgressIndicator()
  else when(route) {
   "list" -> {
    Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){
     IconButton(onClick={model.day(day-1)},enabled=day>LocalDate.now().toEpochDay() && !busy){Icon(Icons.Default.ChevronLeft,"Предыдущая дата")}
     TextButton(onClick={calendar=true}){Text(date(day))}
     IconButton(onClick={model.day(day+1)},enabled=!busy){Icon(Icons.Default.ChevronRight,"Следующая дата")}
    }
    Row { TextButton(onClick={model.day(LocalDate.now().toEpochDay())}){Text("Сегодня")}; FilterChip(selected=allDays,onClick={allDays=!allDays},label={Text("Все даты")}) }
    var menu by remember { mutableStateOf(false) }
    Box { TextButton(onClick={menu=true}){Text("Сортировка: ${state.preferences.sort.label}")}; DropdownMenu(expanded=menu,onDismissRequest={menu=false}){Sort.entries.forEach { order -> DropdownMenuItem(text={Text(order.label)},onClick={model.sort(order);menu=false}) }} }
    val shown=state.tasks.filter { allDays || it.day==day }
    if(shown.isEmpty()) Text("Задач пока нет. Нажмите +, чтобы создать задачу.",modifier=Modifier.padding(vertical=24.dp))
    LazyColumn(verticalArrangement=Arrangement.spacedBy(12.dp),contentPadding=PaddingValues(bottom=96.dp)) { items(shown,key={it.id}) { task ->
     ElevatedCard(Modifier.fillMaxWidth().clickable { selectedId=task.id;route="detail" }) { Column(Modifier.padding(16.dp)) { Text(task.title,style=MaterialTheme.typography.titleMedium);Text("${date(task.day)} в ${time(task.minute)}"); if(task.description.isNotBlank()) Text(task.description,maxLines=2) } }
    } }
   }
   "edit" -> TaskEditor(selectedId,selected,day,busy,{route="list"}) { model.save(it) { route="list" } }
   "detail" -> if(selected==null) Text("Задача удалена") else {
    Text(selected.title,style=MaterialTheme.typography.headlineSmall,modifier=Modifier.padding(vertical=16.dp))
    Text("${date(selected.day)} в ${time(selected.minute)}")
    Text(selected.description.ifBlank { "Без описания" },modifier=Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(vertical=16.dp))
    Button(onClick={route="edit"},enabled=!busy,modifier=Modifier.fillMaxWidth()){Text("Редактировать")}
    OutlinedButton(onClick={deleting=true},enabled=!busy,modifier=Modifier.fillMaxWidth().padding(bottom=16.dp)){Text("Удалить")}
   }
  }
 }
 }
 if(calendar) Calendar(day,{calendar=false}) { model.day(it);calendar=false }
 if(deleting && selected!=null) AlertDialog(onDismissRequest={deleting=false},title={Text("Удалить задачу?")},text={Text(selected.title)},confirmButton={TextButton(onClick={model.delete(selected){deleting=false;route="list"}},enabled=!busy){Text("Удалить")}},dismissButton={TextButton(onClick={deleting=false}){Text("Отмена")}})
}
@Composable
private fun TaskEditor(id: Long, task: Task?, initialDay: Long, busy: Boolean, cancel: () -> Unit, save: (Task) -> Unit) {
 var title by rememberSaveable(id){mutableStateOf(task?.title.orEmpty())}
 var description by rememberSaveable(id){mutableStateOf(task?.description.orEmpty())}
 var day by rememberSaveable(id){mutableStateOf(task?.day ?: initialDay)}
 var clock by rememberSaveable(id){mutableStateOf(time(task?.minute ?: 540))}
 var calendar by rememberSaveable { mutableStateOf(false) }
 val pieces=clock.split(":"); val h=pieces.getOrNull(0)?.toIntOrNull();val m=pieces.getOrNull(1)?.toIntOrNull()
 val validTime=pieces.size==2 && h!=null && h in 0..23 && m!=null && m in 0..59
 Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).imePadding(),verticalArrangement=Arrangement.spacedBy(12.dp)) {
  OutlinedTextField(title,{title=it},label={Text("Название")},singleLine=true,modifier=Modifier.fillMaxWidth().testTag("taskTitle"),enabled=!busy)
  TextButton(onClick={calendar=true},enabled=!busy){Text("Дата: ${date(day)}")}
  OutlinedTextField(clock,{clock=it},label={Text("Время, ЧЧ:ММ")},isError=!validTime,supportingText={Text("От 00:00 до 23:59")},singleLine=true,modifier=Modifier.fillMaxWidth().testTag("taskTime"),enabled=!busy)
  OutlinedTextField(description,{description=it},label={Text("Описание")},minLines=3,modifier=Modifier.fillMaxWidth().testTag("taskDescription"),enabled=!busy)
  Button(onClick={save(Task(id,title,description,day,h!!*60+m!!))},enabled=title.isNotBlank() && validTime && !busy,modifier=Modifier.fillMaxWidth().testTag("saveTask")){Text(if(busy) "Сохранение..." else "Сохранить")}
  TextButton(onClick=cancel,enabled=!busy){Text("Отмена")}
 }
 if(calendar) Calendar(day,{calendar=false}){day=it;calendar=false}
}
@Composable
private fun Calendar(day: Long, dismiss: () -> Unit, select: (Long) -> Unit) {
 val state=rememberDatePickerState(initialSelectedDateMillis=day*86_400_000L)
 DatePickerDialog(onDismissRequest=dismiss,confirmButton={TextButton(onClick={state.selectedDateMillis?.let{select(it/86_400_000L)}},enabled=state.selectedDateMillis!=null){Text("Выбрать")}},dismissButton={TextButton(onClick=dismiss){Text("Отмена")}}){DatePicker(state=state)}
}
