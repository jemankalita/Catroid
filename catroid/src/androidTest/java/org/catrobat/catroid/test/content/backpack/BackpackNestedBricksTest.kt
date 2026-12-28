/*
 * Catroid: An on-device visual programming system for Android devices
 * Copyright (C) 2010-2026  The Catrobat Team
 * (<http://developer.catrobat.org/credits>)
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as
 * published by the Free Software Foundation, either version 3 of the
 * License, or (at your option) any later version.
 *
 * An additional term exception under section 7 of the GNU Affero
 * General Public License, version 3, is available at
 * http://developer.catrobat.org/license_additional_term
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */
package org.catrobat.catroid.test.content.backpack

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.catrobat.catroid.ProjectManager
import org.catrobat.catroid.common.Constants.IMAGE_DIRECTORY_NAME
import org.catrobat.catroid.common.LookData
import org.catrobat.catroid.content.Project
import org.catrobat.catroid.content.Sprite
import org.catrobat.catroid.content.StartScript
import org.catrobat.catroid.content.WhenConditionScript
import org.catrobat.catroid.content.bricks.Brick
import org.catrobat.catroid.content.bricks.ChangeXByNBrick
import org.catrobat.catroid.content.bricks.CompositeBrick
import org.catrobat.catroid.content.bricks.ForeverBrick
import org.catrobat.catroid.content.bricks.FormulaBrick
import org.catrobat.catroid.content.bricks.IfThenLogicBeginBrick
import org.catrobat.catroid.content.bricks.RepeatBrick
import org.catrobat.catroid.content.bricks.SetLookBrick
import org.catrobat.catroid.content.bricks.SetVariableBrick
import org.catrobat.catroid.formulaeditor.Formula
import org.catrobat.catroid.formulaeditor.FormulaElement
import org.catrobat.catroid.formulaeditor.FormulaElement.ElementType
import org.catrobat.catroid.formulaeditor.UserList
import org.catrobat.catroid.formulaeditor.UserVariable
import org.catrobat.catroid.io.ResourceImporter
import org.catrobat.catroid.io.XstreamSerializer
import org.catrobat.catroid.test.utils.TestUtils
import org.catrobat.catroid.ui.controller.BackpackListManager
import org.catrobat.catroid.ui.recyclerview.controller.ScriptController
import org.catrobat.catroid.ui.recyclerview.controller.SpriteController
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertSame
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.java.KoinJavaComponent.inject
import java.io.File

@RunWith(AndroidJUnit4::class)
class BackpackNestedBricksTest {
    private val projectManager: ProjectManager by inject(ProjectManager::class.java)
    private lateinit var backpackListManager: BackpackListManager
    private lateinit var project: Project
    private lateinit var firstSprite: Sprite
    private lateinit var secondSprite: Sprite
    private lateinit var spriteVariable: UserVariable

    @Before
    fun setUp() {
        backpackListManager = BackpackListManager.getInstance()
        TestUtils.clearBackPack(backpackListManager)
        createProject()
    }

    @After
    fun tearDown() {
        TestUtils.deleteProjects(PROJECT_NAME)
        TestUtils.clearBackPack(backpackListManager)
    }

    @Test
    fun unpackedScriptCreatesTheVariableOfABrickInsideALoop() {
        val repeatBrick = RepeatBrick(Formula(REPEAT_TIMES))
        repeatBrick.addBrick(SetVariableBrick(Formula(1), spriteVariable))
        addScriptWith(repeatBrick)

        packAndUnpackScriptInto(secondSprite)
        val unpackedBrick = nestedBrickOf(secondSprite) as SetVariableBrick

        val createdVariable = secondSprite.getUserVariable(VARIABLE_NAME)
        assertNotNull(createdVariable)
        assertSame(createdVariable, unpackedBrick.userVariable)
    }

    @Test
    fun unpackedScriptCreatesTheVariableOfAFormulaInsideAnIf() {
        val ifBrick = IfThenLogicBeginBrick(Formula(1))
        ifBrick.addBrick(ChangeXByNBrick(variableFormula(VARIABLE_NAME)))
        addScriptWith(ifBrick)

        packAndUnpackScriptInto(secondSprite)

        assertNotNull(secondSprite.getUserVariable(VARIABLE_NAME))
    }

    @Test
    fun unpackedScriptRenamesTheVariableOfABrickInsideALoopLikeOneOutside() {
        val foreverBrick = ForeverBrick()
        foreverBrick.addBrick(ChangeXByNBrick(variableFormula(VARIABLE_NAME)))
        addScriptWith(foreverBrick)
        secondSprite.addUserList(UserList(VARIABLE_NAME))

        packAndUnpackScriptInto(secondSprite)
        val unpackedBrick = nestedBrickOf(secondSprite) as FormulaBrick

        assertNotNull(secondSprite.getUserVariable(RENAMED_VARIABLE_NAME))
        val formulaVariables = unpackedBrick.formulas.flatMap { formula ->
            formula.formulaTree.getUserDataRecursive(ElementType.USER_VARIABLE)
        }
        assertEquals(listOf(RENAMED_VARIABLE_NAME), formulaVariables)
    }

    @Test
    fun unpackedScriptCreatesTheVariableOfTheConditionOfItsScript() {
        val script = WhenConditionScript(variableFormula(VARIABLE_NAME))
        script.addBrick(ChangeXByNBrick(1))
        firstSprite.addScript(script)

        packAndUnpackScriptInto(secondSprite)

        assertNotNull(secondSprite.getUserVariable(VARIABLE_NAME))
    }

    @Test
    fun unpackedObjectCreatesTheVariableOfABrickInsideALoop() {
        val repeatBrick = RepeatBrick(Formula(REPEAT_TIMES))
        repeatBrick.addBrick(SetVariableBrick(Formula(1), spriteVariable))
        addScriptWith(repeatBrick)

        val unpackedSprite = packAndUnpackSprite()
        val unpackedBrick = nestedBrickOf(unpackedSprite) as SetVariableBrick

        val createdVariable = unpackedSprite.getUserVariable(VARIABLE_NAME)
        assertNotNull(createdVariable)
        assertSame(createdVariable, unpackedBrick.userVariable)
    }

    @Test
    fun unpackedObjectUsesItsOwnLookInABrickInsideALoop() {
        val setLookBrick = SetLookBrick()
        setLookBrick.look = addLookTo(firstSprite)
        val foreverBrick = ForeverBrick()
        foreverBrick.addBrick(setLookBrick)
        addScriptWith(foreverBrick)

        val unpackedSprite = packAndUnpackSprite()
        val unpackedBrick = nestedBrickOf(unpackedSprite) as SetLookBrick

        assertEquals(1, unpackedSprite.lookList.size)
        assertSame(unpackedSprite.lookList[0], unpackedBrick.look)
    }

    private fun variableFormula(name: String): Formula =
        Formula(FormulaElement(ElementType.USER_VARIABLE, name, null))

    private fun addScriptWith(brick: Brick) {
        val script = StartScript()
        script.addBrick(brick)
        firstSprite.addScript(script)
    }

    private fun addLookTo(sprite: Sprite): LookData {
        XstreamSerializer.getInstance().saveProject(project)
        val imageFile = ResourceImporter.createImageFileFromResourcesInDirectory(
            InstrumentationRegistry.getInstrumentation().context.resources,
            org.catrobat.catroid.test.R.raw.red_image,
            File(project.defaultScene.directory, IMAGE_DIRECTORY_NAME),
            "red_image.bmp",
            1.0
        )
        val look = LookData("look", imageFile)
        sprite.lookList.add(look)
        return look
    }

    private fun packAndUnpackScriptInto(destinationSprite: Sprite) {
        packScript()
        unpackScriptInto(destinationSprite)
    }

    private fun packScript() {
        val bricksToPack = ArrayList<Brick>()
        firstSprite.getScript(0).addToFlatList(bricksToPack)
        ScriptController().pack(BACKPACK_GROUP_NAME, bricksToPack)
    }

    private fun unpackScriptInto(destinationSprite: Sprite) {
        val scriptController = ScriptController()
        projectManager.currentSprite = destinationSprite
        backpackListManager.backpackedScripts[BACKPACK_GROUP_NAME]?.forEach { script ->
            scriptController.unpack(BACKPACK_GROUP_NAME, script, destinationSprite)
        }
    }

    private fun packAndUnpackSprite(): Sprite {
        val spriteController = SpriteController()
        val packedSprite = spriteController.pack(firstSprite)
        return spriteController.unpack(packedSprite, project, project.defaultScene)
    }

    private fun nestedBrickOf(sprite: Sprite): Brick {
        val compositeBrick = sprite.getScript(0).getBrick(0) as CompositeBrick
        return compositeBrick.nestedBricks[0]
    }

    private fun createProject() {
        project = Project(ApplicationProvider.getApplicationContext(), PROJECT_NAME)
        firstSprite = Sprite(FIRST_SPRITE_NAME)
        spriteVariable = UserVariable(VARIABLE_NAME)
        firstSprite.addUserVariable(spriteVariable)
        secondSprite = Sprite("secondSprite")
        project.defaultScene.addSprite(firstSprite)
        project.defaultScene.addSprite(secondSprite)

        projectManager.currentProject = project
        projectManager.currentSprite = firstSprite
    }

    companion object {
        private const val PROJECT_NAME = "BackpackNestedBricksTest"
        private const val BACKPACK_GROUP_NAME = "nested bricks"
        private const val FIRST_SPRITE_NAME = "firstSprite"
        private const val VARIABLE_NAME = "spriteVariable"
        private const val RENAMED_VARIABLE_NAME = "spriteVariable (1)"
        private const val REPEAT_TIMES = 3
    }
}
