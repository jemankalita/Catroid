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
package org.catrobat.catroid.test.content.controller

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.catrobat.catroid.ProjectManager
import org.catrobat.catroid.content.Project
import org.catrobat.catroid.content.Sprite
import org.catrobat.catroid.content.StartScript
import org.catrobat.catroid.content.bricks.AssertUserListsBrick
import org.catrobat.catroid.content.bricks.Brick.BrickData
import org.catrobat.catroid.content.bricks.UserDataBrick
import org.catrobat.catroid.formulaeditor.UserList
import org.catrobat.catroid.io.XstreamSerializer
import org.catrobat.catroid.test.utils.TestUtils
import org.catrobat.catroid.ui.recyclerview.controller.SceneController
import org.junit.After
import org.junit.Assert.assertSame
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.koin.java.KoinJavaComponent.inject

/**
 * Copying a scene creates its physics world, which needs the native libGDX libraries,
 * so this test runs on a device and not with Robolectric.
 */
@RunWith(AndroidJUnit4::class)
class SceneCopyUserDataBrickTest {
    private val projectManager: ProjectManager by inject(ProjectManager::class.java)
    private lateinit var project: Project
    private lateinit var sprite: Sprite
    private lateinit var projectList: UserList

    @Before
    fun setUp() {
        project = Project(ApplicationProvider.getApplicationContext(), PROJECT_NAME)
        projectList = UserList(PROJECT_LIST_NAME)
        project.addUserList(projectList)
        sprite = Sprite(SPRITE_NAME)
        sprite.addUserList(UserList(SPRITE_LIST_NAME))
        project.defaultScene.addSprite(sprite)
        projectManager.currentProject = project
        projectManager.currentSprite = sprite
    }

    @After
    fun tearDown() {
        TestUtils.deleteProjects(PROJECT_NAME)
    }

    @Test
    fun copiedSceneKeepsTheSelectedLists() {
        val brick = AssertUserListsBrick()
        brick.userDataMap[BrickData.ASSERT_LISTS_ACTUAL] = projectList
        brick.userDataMap[BrickData.ASSERT_LISTS_EXPECTED] = sprite.getUserList(SPRITE_LIST_NAME)
        val script = StartScript()
        script.addBrick(brick)
        sprite.addScript(script)
        XstreamSerializer.getInstance().saveProject(project)

        val copiedScene = SceneController().copy(project.defaultScene, project)
        val copiedSprite = copiedScene.getSprite(SPRITE_NAME)
        val copiedBrick = copiedSprite.getScript(0).getBrick(0) as UserDataBrick

        assertSame(projectList, copiedBrick.getUserListWithBrickData(BrickData.ASSERT_LISTS_ACTUAL))
        assertSame(
            copiedSprite.getUserList(SPRITE_LIST_NAME),
            copiedBrick.getUserListWithBrickData(BrickData.ASSERT_LISTS_EXPECTED)
        )
    }

    companion object {
        private const val PROJECT_NAME = "SceneCopyUserDataBrickTest"
        private const val SPRITE_NAME = "sprite"
        private const val PROJECT_LIST_NAME = "projectList"
        private const val SPRITE_LIST_NAME = "spriteList"
    }
}
