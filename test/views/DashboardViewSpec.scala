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

package views

import base.SpecBase
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import play.api.Application
import play.api.i18n.{Messages, MessagesApi}
import play.api.mvc.AnyContentAsEmpty
import play.api.test.FakeRequest
import utils.Formatters
import views.html.DashboardView

import java.time.{Instant, LocalDate}

class DashboardViewSpec extends SpecBase {

  "view" - {
    "with correct LEPP gov banner" in new Setup {
      view().getElementsByClass("govuk-service-navigation__service-name").text() mustBe messages(app)("service.name")
      view().getElementsByClass("govuk-link hmrc-sign-out-nav__link").attr("href") mustBe
        "/accept-your-low-earners-pension-payment/account/sign-out-survey"
    }

    "display correct guidance and text if not locked" in new Setup {
      view().getElementsByTag("h1").text() mustBe messages(app)("dashboard.heading")
    }

    "display correct guidance and text if locked" in new Setup {
      val lockoutExpiry: Instant = Instant.now()
      val time: String = Formatters.fullDateTime(Some(lockoutExpiry), msg)
      val html: String = view(barsLockoutExpiryOpt = Some(lockoutExpiry)).html
      html must include("Important")
      html must include(time)
    }
  }

  trait Setup() {
    val app: Application = applicationBuilder(emptyUserAnswers).build()
    implicit val msg: Messages = messages(app)
    implicit val msgApi: MessagesApi = messageApi(app)
    implicit val request: FakeRequest[AnyContentAsEmpty.type] = FakeRequest("GET", "/some/resource/path")

    def view(currentDate: LocalDate = LocalDate.now(),
             barsLockoutExpiryOpt: Option[Instant] = None): Document = Jsoup.parse(
      app.injector.instanceOf[DashboardView].apply(
        leppSummary = summaryModel,
        backLinkUrl = None,
        continueUrlOpt = Some("some-url"), 
        currentDate = currentDate,
        barsLockoutExpiryOpt = barsLockoutExpiryOpt
      ).body
    )
  }
}
