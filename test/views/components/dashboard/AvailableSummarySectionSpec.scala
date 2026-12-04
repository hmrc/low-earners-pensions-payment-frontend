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

package views.components.dashboard

import base.SpecBase
import models.userAnswers.LeppItemStatus.Available
import models.userAnswers.{LeppItem, LeppSummary}
import org.jsoup.Jsoup
import org.jsoup.nodes.{Document, Element}
import org.jsoup.select.Elements
import play.api.Application
import play.api.i18n.Messages
import play.api.mvc.AnyContentAsEmpty
import play.api.test.FakeRequest
import views.html.components.dashboard.available_summary_section

class AvailableSummarySectionSpec extends SpecBase {

  val availableItems: Seq[LeppItem] = summaryModel.availableItems.get :+
    LeppItem(
      id = "A-25-2",
      taxYear = 2025,
      contributions = 1000,
      taxRate = 0.2,
      entitlement = 200,
      status = Available,
      claimDate = None
    )
  
  "available_summary_section" - {
    "should produce expected HTML element if not locked" in new Setup() {
      val summaryView: Document = view(summaryModel, Some("/href"), false, true)
      summaryView.html must include("""<strong class="govuk-!-font-weight-bold">£200</strong>""")
      summaryView.html must include("To accept this payment, you need to provide us with your bank details.")
      summaryView.html must include("""<a href="/href"""")
      summaryView.getElementById("continue-button").text() mustBe
        messages(app)("dashboard.availablePayments.button.acceptPayment")
      summaryView.getElementById("available-contact-link") mustBe null
      summaryView.getElementById("available-private-beta-contact-link") mustBe null
    }
    
    "show contact number for scenario: removeBreakdownPageEnabled - true, publicBetaContactUsEnabled - false" in new Setup(
      publicBetaContactLinkEnabled = false,
      removeBreakdownPageEnabled = true
    ) {
      val summaryView: Document = view(summaryModel, Some("/href"), false, true)
      summaryView.html must include("""<strong class="govuk-!-font-weight-bold">£200</strong>""")
      summaryView.html must include("To accept this payment, you need to provide us with your bank details.")
      summaryView.html must include("""<a href="/href"""")
      summaryView.getElementById("continue-button").text() mustBe
        messages(app)("dashboard.availablePayments.button.acceptPayment")
      summaryView.getElementById("available-contact-link") mustBe null
      summaryView.getElementById("available-private-beta-contact-link").text() mustBe
        messages(app)("breakdown.p2.privateBeta")
    }

    "show contact link for scenario: removeBreakdownPageEnabled - true, publicBetaContactUsEnabled - true" in new Setup(
      publicBetaContactLinkEnabled = true,
      removeBreakdownPageEnabled = true
    ) {
      val summaryView: Document = view(summaryModel, Some("/href"), false, true)
      summaryView.html must include("""<strong class="govuk-!-font-weight-bold">£200</strong>""")
      summaryView.html must include("To accept this payment, you need to provide us with your bank details.")
      summaryView.html must include("""<a href="/href"""")
      summaryView.getElementById("continue-button").text() mustBe
        messages(app)("dashboard.availablePayments.button.acceptPayment")
      val contactLinkSection: Element = summaryView.getElementById("available-contact-link")
      contactLinkSection.text() must include(messages(app)("breakdown.p2"))

      val contactLinkHyperLink: Elements = contactLinkSection.getElementsByClass("govuk-link")
      contactLinkHyperLink.text() must include(messages(app)("common.contactUs"))
      contactLinkHyperLink.attr("href") mustBe "https://www.gov.uk/find-hmrc-contacts/pension-schemes-general-enquiries"

      summaryView.getElementById("available-private-beta-contact-link") mustBe null
    }

    "should produce expected HTML element when there are multiple available payments" in new Setup(true) {
      val summaryView: Document = view(summaryModel.copy(availableItems = Some(availableItems)), Some("/href"), false, true)
      summaryView.html must include("""<strong class="govuk-!-font-weight-bold">£400</strong>""")
      summaryView.html must include("To accept these payments, you need to provide us with your bank details.")
      summaryView.getElementById("continue-button").text() mustBe
        messages(app)("dashboard.availablePayments.button.acceptPayments")
    }
    
    "should produce expected HTML element when there are no available payments" in new Setup() {
      val summaryView: Document = view(summaryModel, Some("/href"), false, false)
      summaryView.html mustNot include("""<strong class="govuk-!-font-weight-bold">£200</strong>""")
      summaryView.html mustNot include("To accept these payments, you need to provide us with your bank details.")
      summaryView.html mustNot include("""<a href="/href"""")
      summaryView.html mustNot include("""<a href="/href"""")
    }

    "display 'view payment' button when locked out and continue URL defined" in new Setup() {
      val summaryView: Document = view(summaryModel, Some("/href"), true, true)
      summaryView.getElementById("continue-button").text() mustBe
        messages(app)("dashboard.availablePayments.button.viewPayment")
    }

    "not display 'view payment' button when locked out and continue URL not defined" in new Setup() {
      val summaryView: Document = view(summaryModel, None, true, true)
      summaryView.getElementById("continue-button") mustBe null
    }

    "display 'view payments' button when locked out for multiple" in new Setup() {
      val summaryView: Document = view(summaryModel.copy(availableItems = Some(availableItems)), Some("/href"), true, true)
      summaryView.getElementById("continue-button").text() mustBe
        messages(app)("dashboard.availablePayments.button.viewPayments")
    }
  }

  trait Setup(publicBetaContactLinkEnabled: Boolean = false,
              removeBreakdownPageEnabled: Boolean = false) {
    val app: Application = applicationBuilder(
      userAnswers = emptyUserAnswers,
      servicesConfig = servicesConfig(removeBreakdownPageEnabled) ++ Map(
        "feature-switch.publicBetaContactUsEnabled" -> publicBetaContactLinkEnabled
      )
    ).build()
    implicit val msg: Messages = messages(app)
    implicit val request: FakeRequest[AnyContentAsEmpty.type] = FakeRequest("GET", "/some/resource/path")
    
    def view(leppSummary: LeppSummary,
             continueUrlOpt: Option[String],
             barsLockFlag: Boolean,
             hasAvailableItems: Boolean): Document = Jsoup.parse(
      app.injector.instanceOf[available_summary_section].apply(
        leppSummary = leppSummary,
        continueUrlOpt = continueUrlOpt,
        barsLockFlag = barsLockFlag,
        hasAvailableItems = hasAvailableItems
      ).body
    )
  }
}
