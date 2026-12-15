package by.andd3dfx.rabotaby.crawler;

import by.andd3dfx.crawler.engine.WebCrawler;
import by.andd3dfx.rabotaby.dto.VacancyData;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Crawler to extract data from <a href="https://rabota.by">rabota.by</a> vacancies aggregator
 */
@Slf4j
public class RabotaByWebCrawler extends WebCrawler<VacancyData> {

    private static final String BASE_URL = "http://rabota.by";
    private static final int ITEMS_ON_PAGE = 50;
    private static final String INITIAL_STATE_ID = "HH-Lux-InitialState";
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    public String buildStartingSearchUrl(String searchString) {
        final var format = BASE_URL
                + "/search/vacancy?area=1002&text=%s&page=%d&items_on_page=" + ITEMS_ON_PAGE
                + "&hhtmFromLabel=vacancy_search_line";
        return String.format(format, searchString, 0);
    }

    @SneakyThrows
    @Override
    protected Document retrieveDocument(String pageUrl, long throttlingDelayMs) {
        if (!pageUrl.contains("/search/vacancy")) {
            return super.retrieveDocument(pageUrl, throttlingDelayMs);
        }
        Thread.sleep(throttlingDelayMs);
        String html = Jsoup.connect(pageUrl).userAgent("Mozilla").execute().body();
        Document document = Jsoup.parse(html, pageUrl);
        enrichWithInitialState(document, html);
        return document;
    }

    @SneakyThrows
    private static void enrichWithInitialState(Document document, String html) {
        int stateIdIndex = html.indexOf("id=\"" + INITIAL_STATE_ID + "\"");
        if (stateIdIndex < 0) {
            throw new IllegalStateException("Initial state " + INITIAL_STATE_ID + " not found");
        }
        int start = html.indexOf('>', stateIdIndex) + 1;
        int end = html.indexOf("</template>", start);
        if (start <= 0 || end < 0) {
            throw new IllegalStateException("Malformed initial state " + INITIAL_STATE_ID);
        }
        String stateJson = html.substring(start, end)
                .replace("&#34;", "\"")
                .replace("&quot;", "\"")
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .replace("&#39;", "'")
                .replace("&amp;", "&");
        JsonNode vacancies = OBJECT_MAPPER.readTree(stateJson)
                .path("vacancySearchResult").path("vacancies");
        if (!vacancies.isArray()) {
            throw new IllegalStateException("vacancySearchResult.vacancies not found in initial state");
        }

        document.select("a[data-qa=serp-item__title]").remove();
        Element body = document.body();
        for (JsonNode vacancy : vacancies) {
            String href = vacancy.path("links").path("desktop").asText("");
            if (StringUtils.isBlank(href)) {
                String vacancyId = vacancy.path("vacancyId").asText("");
                if (StringUtils.isBlank(vacancyId)) {
                    continue;
                }
                href = BASE_URL + "/vacancy/" + vacancyId;
            }
            body.appendElement("a")
                    .attr("data-qa", "serp-item__title")
                    .attr("href", href);
        }
    }

    @Override
    protected Elements extractElements(Document document) {
        return document.select("a[data-qa=serp-item__title]");
    }

    @Override
    protected String extractNextUrl(Document document) {
        Elements pagesATags = document.select("a[data-qa=pager-page]");
        Element currentPage = pagesATags.select("[aria-current=true]").first();
        if (currentPage != null) {
            int nextIndex = pagesATags.indexOf(currentPage) + 1;
            if (nextIndex < pagesATags.size()) {
                return BASE_URL + pagesATags.get(nextIndex).attr("href");
            }
            return null;
        }
        Element pagerNext = document.selectFirst("a[data-qa=pager-next]");
        if (pagerNext != null && StringUtils.isNotBlank(pagerNext.attr("href"))) {
            return BASE_URL + pagerNext.attr("href");
        }
        return null;
    }

    @SneakyThrows
    @Override
    protected VacancyData mapElementToData(Element element, long throttlingDelayMs) {
        String searchUrl = element.select("a").attr("href");
        log.info("Retrieve vacancy details for {}", searchUrl);
        Document document = retrieveDocument(searchUrl, throttlingDelayMs);

        return VacancyData.builder()
                .url(document.baseUri())
                .companyName(extractCompanyName(document))
                .experience(extractExperience(document))
                .textContent(extractTextContent(document))
                .salary(extractSalary(document))
                .keywords(extractKeywords(document))
                .address(extractAddress(document))
                .workFormat(extractWorkFormat(document))
                .build();
    }

    /**
     * Структурированное поле вакансии на hh/rabota: «Формат работы» (удалённо, гибрид, на месте работодателя, …).
     */
    private static String extractWorkFormat(Document document) {
        String raw = StringUtils.trimToNull(document.select("p[data-qa=work-formats-text]").text());
        if (raw == null) {
            return null;
        }
        String label = "Формат работы";
        if (raw.length() > label.length() && raw.substring(0, label.length()).equalsIgnoreCase(label)) {
            int colon = raw.indexOf(':');
            if (colon >= 0) {
                return StringUtils.trimToNull(raw.substring(colon + 1));
            }
        }
        return raw;
    }

    private static String extractCompanyName(Document document) {
        var elements = document.select("a[data-qa=vacancy-company-name]");
        if (elements.isEmpty()) {
            return null;
        }
        return elements.getFirst().text();
    }

    private String extractExperience(Document document) {
        return StringUtils.trimToNull(
                document.select("span[data-qa=vacancy-experience]").text()
        );
    }

    private static String extractTextContent(Document document) {
        return document.select("div[data-qa=vacancy-description]").text();
    }

    private String extractSalary(Document document) {
        return StringUtils.trimToNull(
                document.select("span[data-qa=vacancy-salary-compensation-type-net]").text()
        );
    }

    private static Set<String> extractKeywords(Document document) {
        return document.select("li[data-qa=skills-element]")
                .stream()
                .map(Element::text)
                .flatMap(keyword -> Arrays.asList(keyword.split(", ")).stream())
                .flatMap(keyword -> Arrays.asList(keyword.split(" & ")).stream())
                .collect(Collectors.toSet());
    }

    private static String extractAddress(Document document) {
        var elements = document.select("span[data-qa=vacancy-view-raw-address]");
        if (elements.isEmpty()) {
            return null;
        }
        return elements.getFirst().text();
    }
}
