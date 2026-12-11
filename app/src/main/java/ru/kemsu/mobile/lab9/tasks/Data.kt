package ru.kemsu.mobile.lab9.tasks

import android.app.Application
import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import androidx.room.*
import kotlinx.coroutines.flow.*
import java.io.IOException
import java.time.LocalDate
import java.text.Collator
import java.util.Locale

@Entity(tableName = "tasks")
data class Task(@PrimaryKey(autoGenerate = true) val id: Long = 0, val title: String, val description: String, val day: Long, val minute: Int)
@Dao
interface TaskDao {
 @Query("SELECT * FROM tasks ORDER BY day, minute, id") fun observe(): Flow<List<Task>>
 @Insert suspend fun insert(task: Task): Long
 @Update suspend fun update(task: Task)
 @Delete suspend fun delete(task: Task)
}
@Database(entities = [Task::class], version = 1, exportSchema = true)
abstract class TaskDatabase : RoomDatabase() { abstract fun tasks(): TaskDao }
enum class Sort(val label: String) { DATE_ASC("Сначала ранние"), DATE_DESC("Сначала поздние"), ALPHABET("По алфавиту") }
data class Preferences(val day: Long = LocalDate.now().toEpochDay(), val sort: Sort = Sort.DATE_ASC)
// DataStore передаётся через конструктор: репозиторий не создаёт собственный экземпляр.
class PreferencesRepository(private val store: DataStore<androidx.datastore.preferences.core.Preferences>) {
 private val dateKey = longPreferencesKey("selected_day")
 private val sortKey = stringPreferencesKey("sort_order")
 val preferences = store.data.catch { if (it is IOException) emit(emptyPreferences()) else throw it }.map { p ->
  Preferences(p[dateKey] ?: LocalDate.now().toEpochDay(), Sort.entries.find { it.name == p[sortKey] } ?: Sort.DATE_ASC)
 }
 suspend fun selectDay(day: Long) { store.edit { it[dateKey] = day } }
 suspend fun selectSort(sort: Sort) { store.edit { it[sortKey] = sort.name } }
}
class TasksRepository(private val dao: TaskDao) {
 val tasks = dao.observe()
 suspend fun save(task: Task) { require(task.title.isNotBlank() && task.minute in 0..1439); if(task.id == 0L) dao.insert(task.copy(title=task.title.trim())) else dao.update(task.copy(title=task.title.trim())) }
 suspend fun delete(task: Task) = dao.delete(task)
}
fun sortedTasks(tasks: List<Task>, sort: Sort): List<Task> = when(sort) {
 Sort.DATE_ASC -> tasks.sortedWith(compareBy<Task> { it.day }.thenBy { it.minute }.thenBy { it.id })
 Sort.DATE_DESC -> tasks.sortedWith(compareByDescending<Task> { it.day }.thenByDescending { it.minute }.thenBy { it.id })
 Sort.ALPHABET -> { val collator=Collator.getInstance(Locale.forLanguageTag("ru")); tasks.sortedWith { a,b -> val c=collator.compare(a.title.lowercase(),b.title.lowercase()); if(c==0) a.id.compareTo(b.id) else c } }
}
val Context.taskPreferences by preferencesDataStore("task_preferences")
class TasksApplication : Application() {
 val database by lazy { Room.databaseBuilder(this, TaskDatabase::class.java, "tasks.db").build() }
 val tasks by lazy { TasksRepository(database.tasks()) }
 val preferences by lazy { PreferencesRepository(taskPreferences) }
}
