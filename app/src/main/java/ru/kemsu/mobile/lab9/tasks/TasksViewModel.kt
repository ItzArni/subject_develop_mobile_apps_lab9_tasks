package ru.kemsu.mobile.lab9.tasks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class TasksState(val tasks: List<Task> = emptyList(), val preferences: Preferences = Preferences(), val loaded: Boolean = false)
class TasksViewModel(private val repository: TasksRepository, private val settings: PreferencesRepository) : ViewModel() {
 val state = combine(repository.tasks, settings.preferences) { tasks,prefs -> TasksState(sortedTasks(tasks,prefs.sort),prefs,true) }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), TasksState())
 val error = MutableStateFlow<String?>(null)
 val busy = MutableStateFlow(false)
 fun day(value: Long) = action { settings.selectDay(value) }
 fun sort(value: Sort) = action { settings.selectSort(value) }
 fun save(task: Task, done: () -> Unit) = action { repository.save(task); done() }
 fun delete(task: Task, done: () -> Unit) = action { repository.delete(task); done() }
 private fun action(block: suspend () -> Unit) {
  if(busy.value) return
  busy.value=true
  viewModelScope.launch { try { error.value=null; block() } catch(e: Exception) { if(e is kotlinx.coroutines.CancellationException) throw e; error.value="Не удалось сохранить данные. Повторите попытку." } finally { busy.value=false } }
 }
}
