package ru.kemsu.mobile.lab9.tasks
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import java.io.File
@RunWith(AndroidJUnit4::class)
class StorageTest {
 private val context: Context = ApplicationProvider.getApplicationContext()
 private lateinit var db: TaskDatabase
 @Before fun setup(){ db=Room.inMemoryDatabaseBuilder(context,TaskDatabase::class.java).build() }
 @After fun close(){db.close()}
 @Test fun createReadUpdateDelete()=runBlocking {
  val dao=db.tasks(); val id=dao.insert(Task(title="Задача",description="Описание",day=21000,minute=600))
  val created=dao.observe().first().single();assertEquals(id,created.id);assertEquals("Описание",created.description)
  dao.update(created.copy(title="Изменено",minute=720));val changed=dao.observe().first().single(); assertEquals("Изменено",changed.title);assertEquals(720,changed.minute)
  dao.delete(changed); assertTrue(dao.observe().first().isEmpty())
 }
 @Test fun diskDatabaseSurvivesReopening()=runBlocking {
  val name="test-${System.nanoTime()}.db"
  var disk=Room.databaseBuilder(context,TaskDatabase::class.java,name).build()
  try { disk.tasks().insert(Task(title="Сохранено",description="На диске",day=21001,minute=550));disk.close()
   disk=Room.databaseBuilder(context,TaskDatabase::class.java,name).build();assertEquals("Сохранено",disk.tasks().observe().first().single().title)
  } finally {disk.close();context.deleteDatabase(name)}
 }
 @Test fun settingsSurviveReopening()=runBlocking {
  val file=File(context.cacheDir,"settings-${System.nanoTime()}.preferences_pb")
  var scope=CoroutineScope(SupervisorJob()+Dispatchers.IO)
  try {
   val repository=PreferencesRepository(PreferenceDataStoreFactory.create(scope=scope,produceFile={file}))
   repository.selectDay(21002);repository.selectSort(Sort.ALPHABET)
   assertEquals(Preferences(21002,Sort.ALPHABET),repository.preferences.first())
   scope.coroutineContext[Job]!!.cancelAndJoin()
   scope=CoroutineScope(SupervisorJob()+Dispatchers.IO)
   val reopened=PreferencesRepository(PreferenceDataStoreFactory.create(scope=scope,produceFile={file}))
   assertEquals(Preferences(21002,Sort.ALPHABET),reopened.preferences.first())
  } finally {scope.coroutineContext[Job]!!.cancelAndJoin();file.delete()}
 }
 @Test fun settingsUpdatesPreserveOtherPreference()=runBlocking {
  val file=File(context.cacheDir,"settings-${System.nanoTime()}.preferences_pb");val scope=CoroutineScope(SupervisorJob()+Dispatchers.IO)
  try {val repo=PreferencesRepository(PreferenceDataStoreFactory.create(scope=scope,produceFile={file}));repo.selectSort(Sort.DATE_DESC);repo.selectDay(21003);assertEquals(Preferences(21003,Sort.DATE_DESC),repo.preferences.first())}finally{scope.coroutineContext[Job]!!.cancelAndJoin();file.delete()}
 }
 @Test fun repositoryRejectsBlankTitleAndInvalidTime()=runBlocking {
  val repo=TasksRepository(db.tasks())
  for(task in listOf(Task(title="  ",description="",day=21000,minute=0),Task(title="Test",description="",day=21000,minute=1440))){try {repo.save(task);fail("Invalid task accepted")}catch(expected:IllegalArgumentException){}}
  assertTrue(db.tasks().observe().first().isEmpty())
 }
}
