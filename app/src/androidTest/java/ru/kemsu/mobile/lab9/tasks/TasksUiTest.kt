package ru.kemsu.mobile.lab9.tasks
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Rule
import org.junit.Test
class TasksUiTest {
 @get:Rule val rule=createAndroidComposeRule<MainActivity>()
 @Test fun taskCanBeCreatedEditedAndDeleted(){
  rule.waitUntil(10000){rule.onAllNodesWithTag("addTask").fetchSemanticsNodes().isNotEmpty()}
  rule.onNodeWithTag("addTask").performClick()
  rule.onNodeWithTag("saveTask").assertIsNotEnabled()
  rule.onNodeWithTag("taskTitle").performTextInput("UI task ${System.nanoTime()}")
  rule.onNodeWithTag("taskDescription").performTextInput("Description")
  rule.onNodeWithTag("taskTime").performTextReplacement("25:00")
  rule.onNodeWithTag("saveTask").assertIsNotEnabled()
  rule.onNodeWithTag("taskTime").performTextReplacement("10:30")
  rule.onNodeWithTag("saveTask").performScrollTo().performClick()
  rule.waitUntil(10000){rule.onAllNodesWithText("Description").fetchSemanticsNodes().isNotEmpty()}
  rule.onNodeWithText("Description").performClick()
  rule.onNodeWithText("Редактировать").performClick()
  rule.onNodeWithTag("taskTitle").performTextReplacement("Edited task ${System.nanoTime()}")
  rule.onNodeWithTag("taskDescription").performTextReplacement("Edited description")
  rule.onNodeWithTag("saveTask").performScrollTo().performClick()
  rule.waitUntil(10000){rule.onAllNodesWithText("Edited description").fetchSemanticsNodes().isNotEmpty()}
  rule.onNodeWithText("Edited description").performClick()
  rule.onNodeWithText("Удалить").performClick()
  rule.onAllNodesWithText("Удалить").onLast().performClick()
  rule.waitUntil(10000){rule.onAllNodesWithTag("addTask").fetchSemanticsNodes().isNotEmpty()}
  rule.onNodeWithText("Edited description").assertDoesNotExist()
 }
}
