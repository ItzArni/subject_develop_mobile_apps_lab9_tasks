package ru.kemsu.mobile.lab9.tasks
import org.junit.Test
import org.junit.Assert.assertEquals
class SortingTest {
 private val tasks=listOf(Task(1,"Яблоко","",12,600),Task(2,"арбуз","",10,700),Task(3,"Банан","",12,500))
 @Test fun dateAscendingIncludesTime(){assertEquals(listOf(2L,3L,1L),sortedTasks(tasks,Sort.DATE_ASC).map{it.id})}
 @Test fun dateDescendingIncludesTime(){assertEquals(listOf(1L,3L,2L),sortedTasks(tasks,Sort.DATE_DESC).map{it.id})}
 @Test fun russianAlphabetIgnoresCase(){assertEquals(listOf(2L,3L,1L),sortedTasks(tasks,Sort.ALPHABET).map{it.id})}
}
