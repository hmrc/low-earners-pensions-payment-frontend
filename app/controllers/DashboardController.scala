/*
 * Copyright 2026 HM Revenue & Customs
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package controllers

import com.google.inject.{Inject, Singleton}
import config.AppConfig
import controllers.actions.{DataRetrievalAction, IdentifierAction, NoRedirectBarsLockoutAction, StartPageCheckEligibilityActionBuilder}
import controllers.common.BarsLeppBaseController
import navigation.Navigator
import pages.DashboardPage
import play.api.mvc.{Action, AnyContent, MessagesControllerComponents}
import services.SessionCacheService
import utils.DateTime
import viewmodels.NormalMode
import views.html.DashboardView

import scala.concurrent.{ExecutionContext, Future}

@Singleton
class DashboardController @Inject()(identify: IdentifierAction,
                                    barsLockout: NoRedirectBarsLockoutAction,
                                    getData: DataRetrievalAction,
                                    checkEligibility: StartPageCheckEligibilityActionBuilder,
                                    val sessionService: SessionCacheService,
                                    val controllerComponents: MessagesControllerComponents,
                                    view: DashboardView,
                                    navigator: Navigator,
                                    dateTime: DateTime,
                                    appConfig: AppConfig)
                                   (implicit val ec: ExecutionContext)
  extends BarsLeppBaseController(identify, barsLockout, getData, checkEligibility.create(withCaching = true)) {

  def onPageLoad(): Action[AnyContent] = handle { implicit request =>
    import request.barsLockoutExpiryOpt

    val continueUrlOpt: Option[String] = (appConfig.removeBreakdownPageEnabled, barsLockoutExpiryOpt.isDefined) match {
      case (false, _) => Some(navigator.nextPage(DashboardPage, NormalMode).url)
      case (true, false) => Some(routes.WhatAreYourBankDetailsController.onPageLoad(NormalMode).url)
      case _ => None
    }
    
    Future.successful(
      Ok(
        view(
          leppSummary = request.leppSummary,
          backLinkUrl = Some(backLinkUrl(NormalMode, DashboardPage).url),
          continueUrlOpt = continueUrlOpt,
          currentDate = dateTime.getDate,
          barsLockoutExpiryOpt = barsLockoutExpiryOpt
        )
      )
    )
  }
}

