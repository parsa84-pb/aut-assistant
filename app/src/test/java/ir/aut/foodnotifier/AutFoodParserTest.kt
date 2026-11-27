package ir.aut.foodnotifier

import ir.aut.foodnotifier.data.model.Cafeteria
import ir.aut.foodnotifier.data.model.FacilityType
import ir.aut.foodnotifier.data.model.Gender
import ir.aut.foodnotifier.data.remote.AutFoodParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AutFoodParserTest {

    @Test
    fun `parses published and reserved food items from PhoneView only`() {
        val html = """
            <div class="PhoneView" style="display: block;">
                <div class="dayContainer">
                    <span class="day">شنبه</span>
                    <span class="date">1405/09/07</span>
                </div>
                <div style="display: flex; flex-direction: row; flex-wrap: wrap; clear: both;">
                    <div class="reserveFoodMeal">
                        <span class="TimeMeal">ناهار</span>
                    </div>
                    <div id="MealDiv" class="WeekMeal">
                        <label class="reserveFoodType">غذا</label>
                        <div class="foodMainCnt">
                            <div class="reserveFoodFoodDiv">
                                <input type="checkbox" class="reserveFoodCheckBox"
                                    id="rr0fp1dd2026_11_28ppp00-00dt2026_11_28ppp00-00me5dm5fo121ftf2026_11_18ppp10-00ftt2026_11_18ppp15-00gff2026_11_18ppp10-00gft2026_11_18ppp15-00rest1---4dd0d9f7"
                                    data-precount="0" data-prechecked="False">
                                <label class="reserveFoodCheckBox">
                                    چلوخورش قورمه سبزي+ماست
                                    <span class="reserveFoodType">350,000</span>
                                </label>
                            </div>
                        </div>
                        <div class="foodMainCnt">
                            <div class="reserveFoodFoodDiv">
                                <input type="checkbox" class="reserveFoodCheckBox"
                                    id="rr1760051fp17dd2026_11_28ppp00-00dt2026_11_28ppp00-00me5dm5fo323ftf2026_11_18ppp10-00ftt2026_11_18ppp15-00gff2026_11_28ppp10-00gft2026_11_28ppp15-00rest1---d3ce7eae"
                                    data-precount="1" data-prechecked="True"
                                    checked="checked" disabled="disabled">
                                <label class="reserveFoodCheckBox">
                                    چلو مرغ ترش
                                    <span class="reserveFoodType">350,000</span>
                                </label>
                            </div>
                        </div>
                    </div>
                </div>
            </div>
            <div class="DesktopView" style="display: none;">
                <input type="checkbox" class="reserveFoodCheckBox" id="duplicate_ignore">
            </div>
        """.trimIndent()

        val caf = Cafeteria(id = 1, name = "سلف برادران دانشگاه")
        val result = AutFoodParser.parseWeekHtml(html, caf)

        assertTrue(result.hasPublishedMenu)
        assertEquals(listOf("1405/09/07"), result.weekDates)
        assertEquals(2, result.foods.size)

        val first = result.foods[0]
        assertEquals("چلوخورش قورمه سبزي+ماست", first.name)
        assertEquals(350_000L, first.priceRial)
        assertEquals("ناهار", first.mealName)
        assertFalse(first.isReserved)
        assertTrue(first.isEnabled)

        val second = result.foods[1]
        assertEquals("چلو مرغ ترش", second.name)
        assertTrue(second.isReserved)
        assertFalse(second.isEnabled)
        assertEquals(1760051L, second.reserveRecordId)
    }

    @Test
    fun `detects unpublished next week menu when only dayContainer divs exist`() {
        val html = """
            <div class="PhoneView" style="display: block;">
                <div class="dayContainer">
                    <span class="day">شنبه</span>
                    <span class="date">1405/09/14</span>
                </div>
                <div class="dayContainer">
                    <span class="day">یکشنبه</span>
                    <span class="date">1405/09/15</span>
                </div>
            </div>
        """.trimIndent()

        val caf = Cafeteria(id = 1, name = "سلف برادران دانشگاه")
        val result = AutFoodParser.parseWeekHtml(html, caf)

        assertFalse(result.hasPublishedMenu)
        assertEquals(listOf("1405/09/14", "1405/09/15"), result.weekDates)
        assertTrue(result.foods.isEmpty())
    }

    @Test
    fun `filters cafeterias accurately by gender`() {
        val json = """
            [
              {"id": 1, "value": "سلف برادران دانشگاه"},
              {"id": 5, "value": "سلف خواهران دانشگاه"},
              {"id": 30, "value": "رستوران کلانا"},
              {"id": 19, "value": "سلف بیرون بر خواهران"}
            ]
        """.trimIndent()

        val all = AutFoodParser.parseCafeteriasJson(json, 27)
        val maleList = all.filter { Gender.MALE.matchesCafeteriaName(it.name) }.map { it.id }
        val femaleList = all.filter { Gender.FEMALE.matchesCafeteriaName(it.name) }.map { it.id }

        assertEquals(listOf(30, 1), maleList)
        assertEquals(listOf(30, 19, 5), femaleList)
    }

    @Test
    fun `parses CAS login form hidden tokens`() {
        val casHtml = """
            <html><body>
              <form id="fm1" action="login" method="post">
                <input id="username" name="username" type="text" />
                <input id="password" name="password" type="password" />
                <input type="hidden" name="execution" value="e1s1" />
                <input type="hidden" name="_eventId" value="submit" />
                <input type="hidden" name="geolocation" value="" />
              </form>
            </body></html>
        """.trimIndent()

        val form = AutFoodParser.parseCasLoginForm(
            "https://accounts.aut.ac.ir/cas/login?service=https://food.aut.ac.ir/Account/CasLogin",
            casHtml
        )
        assertNotNull(form)
        assertEquals("e1s1", form!!.hiddenFields["execution"])
        assertEquals("submit", form.hiddenFields["_eventId"])
        assertFalse(form.hasCaptcha)
    }

    @Test
    fun `extracts GetReservePage keys when data precedes url or uses jquery post`() {
        val htmlDataBeforeUrl = """
            <html><body>
              <select id="PersonGroup"><option value="27">روزانه</option></select>
              <script>
                $.ajax({
                    type: 'POST',
                    data: { selectedPersonGroupId: $('#PersonGroup').val(), restaurantId: $('#Restaurant').val() },
                    url: '/Reserves/GetReservePage'
                });
              </script>
            </body></html>
        """.trimIndent()

        val cfg1 = AutFoodParser.parseReservesPageConfig(htmlDataBeforeUrl)
        assertEquals("selectedPersonGroupId", cfg1.personGroupParamName)
        assertEquals("restaurantId", cfg1.restaurantParamName)

        val htmlJqueryPost = """
            <html><body>
              <script>
                $.post('/Reserves/GetReservePage', { personGroupId: 27, selectedRestaurantId: 23 }, function(res) {});
              </script>
            </body></html>
        """.trimIndent()

        val cfg2 = AutFoodParser.parseReservesPageConfig(htmlJqueryPost)
        assertEquals("personGroupId", cfg2.personGroupParamName)
        assertEquals("selectedRestaurantId", cfg2.restaurantParamName)
    }

    @Test
    fun `parses sports pool and gym slots and builds reserve payloads`() {
        val poolHtml = """
            <div class="PhoneView" style="display: block;">
              <div class="dayContainer">
                <span class="day">شنبه</span>
                <span class="date">1405/09/07</span>
              </div>
              <div style="display: flex;">
                <div class="reserveFoodMeal">
                  <span class="TimeMeal">سانس 15:00 - 13:00</span>
                </div>
                <div id="MealDiv" class="WeekMeal">
                  <label class="reserveFoodType">تربیت بدنی</label>
                  <div class="foodMainCnt">
                    <div class="reserveFoodFoodDiv">
                      <input type="checkbox" class="reserveFoodCheckBox"
                        id="rr0fp29dd2026_11_28ppp00-00dt2026_11_28ppp00-00me21dm21fo366ftf2026_11_07ppp13-00ftt2026_11_07ppp15-00gff2026_11_07ppp13-00gft2026_11_07ppp15-00rest25---eec31e6f"
                        data-precount="0" data-prechecked="False">
                      <label class="reserveFoodCheckBox">
                        استخر
                        <span class="reserveFoodType">100,000</span>
                      </label>
                    </div>
                  </div>
                </div>
              </div>
            </div>
        """.trimIndent()

        val poolCaf = Cafeteria(
            id = 25,
            name = "استخر پسران",
            personGroupId = 60,
            facilityType = FacilityType.POOL
        )
        val parsed = AutFoodParser.parseWeekHtml(poolHtml, poolCaf)
        assertEquals(1, parsed.foods.size)
        val item = parsed.foods[0]
        assertEquals(FacilityType.POOL, item.facilityType)
        assertEquals(60, item.personGroupId)
        assertEquals("سانس 15:00 - 13:00", item.mealName)
        assertEquals("استخر", item.name)
        assertEquals(100_000L, item.priceRial)
        assertTrue(item.isEnabled)
        assertFalse(item.isReserved)

        val lookupReserve = AutFoodParser.findReservePayloadForItem(poolHtml, item, targetReserved = true)
        assertNotNull(lookupReserve)
        assertFalse(lookupReserve!!.alreadyInDesiredState)
        assertTrue(lookupReserve.dataString.endsWith("tfco1pco0options||diet:0"))

        val responseHtml = """
            <span id="reserveCredit">420,000</span>
            <script>
              var message = new Array();
              message.push("ثبت با موفقیت انجام شد");
              message.push("true");
            </script>
        """.trimIndent()
        val (ok, msg, credit) = AutFoodParser.parseReserveActionResponse(responseHtml)
        assertTrue(ok)
        assertEquals("ثبت با موفقیت انجام شد", msg)
        assertEquals("420,000 ریال", credit)

        val errHtml = """
            <script>
              var message = new Array();
              message.push("ثبت با مشکل مواجه شده است لطفا دوباره امتحان کنید");
              message.push("false");
            </script>
        """.trimIndent()
        val (failOk, failMsg, _) = AutFoodParser.parseReserveActionResponse(errHtml)
        assertFalse(failOk)
        assertEquals("ثبت با مشکل مواجه شده است لطفا دوباره امتحان کنید", failMsg)
    }

    @Test
    fun resolveActiveGroupsForConfig_supportsDormAndSupplementaryWithoutCrossGender() {
        val dormMaleConfig = ir.aut.foodnotifier.data.model.ReservesPageConfig(
            userProfile = ir.aut.foodnotifier.data.model.UserProfile(),
            personGroups = mapOf(
                28 to "دانشجویان روزانه خوابگاهی",
                47 to "غذای مکمل خوابگاهی",
                60 to "استخر پسران",
                62 to "بدنسازی پسران"
            )
        )
        val dormGroups = ir.aut.foodnotifier.data.remote.AutFoodClient.resolveActiveGroupsForConfig(
            dormMaleConfig,
            ir.aut.foodnotifier.data.model.Gender.MALE
        )
        assertEquals(listOf(28, 47, 60, 62), dormGroups.map { it.first })
        assertEquals(
            listOf(
                ir.aut.foodnotifier.data.model.FacilityType.FOOD,
                ir.aut.foodnotifier.data.model.FacilityType.FOOD,
                ir.aut.foodnotifier.data.model.FacilityType.POOL,
                ir.aut.foodnotifier.data.model.FacilityType.GYM
            ),
            dormGroups.map { it.third }
        )

        val nonDormFemaleConfig = ir.aut.foodnotifier.data.model.ReservesPageConfig(
            userProfile = ir.aut.foodnotifier.data.model.UserProfile(),
            personGroups = mapOf(
                27 to "دانشجویان روزانه",
                46 to "غذای مکمل",
                60 to "استخر پسران",
                61 to "استخر دختران",
                62 to "بدنسازی پسران",
                63 to "بدنسازی دختران"
            )
        )
        val nonDormGroups = ir.aut.foodnotifier.data.remote.AutFoodClient.resolveActiveGroupsForConfig(
            nonDormFemaleConfig,
            ir.aut.foodnotifier.data.model.Gender.FEMALE
        )
        assertEquals(listOf(27, 46, 61, 63), nonDormGroups.map { it.first })

        assertTrue(ir.aut.foodnotifier.data.model.Gender.MALE.matchesCafeteriaName("فروشگاه صبحانه- دیلی مارکت"))
        assertTrue(ir.aut.foodnotifier.data.model.Gender.MALE.matchesCafeteriaName("سلف شام خوابگاه برادران"))
        assertFalse(ir.aut.foodnotifier.data.model.Gender.MALE.matchesCafeteriaName("سلف شام خوابگاه خواهران"))
    }
}
