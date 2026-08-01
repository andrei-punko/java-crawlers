# Collection of Java-based Web crawlers

[![Java CI with Maven](https://github.com/andrei-punko/java-crawlers/actions/workflows/maven.yml/badge.svg)](https://github.com/andrei-punko/java-crawlers/actions/workflows/maven.yml)

## Prerequisites

- Maven 3
- JDK 21

## How to build

```
mvn clean install
```

## Common crawler functionality

- Your crawler should extend [WebCrawler](crawler-engine/src/main/java/by/andd3dfx/crawler/engine/WebCrawler.java)
  base crawler class
- DTO class which describes collected data should implement
  [CrawlerData](crawler-engine/src/main/java/by/andd3dfx/crawler/dto/CrawlerData.java) marker interface

## Crawler for Orthodox torrent tracker [pravtor.ru](http://pravtor.ru)

Check [PravtorRuWebCrawler](pravtor.ru-crawler/src/main/java/by/andd3dfx/pravtor/crawler/PravtorRuWebCrawler.java) for
details

To make search - use [run-search](pravtor.ru-crawler/run-search.bat) script in [pravtor.ru-crawler folder](pravtor.ru-crawler).  
Collected data will be placed into [result.xls](pravtor.ru-crawler/sandbox/result.xls) file in [sandbox folder](pravtor.ru-crawler/sandbox)

## Crawler for vacancies aggregator [rabota.by](http://rabota.by)

Check [RabotaByWebCrawler](rabota.by-crawler/src/main/java/by/andd3dfx/rabotaby/crawler/RabotaByWebCrawler.java) for
details

To make search - use [run-search](rabota.by-crawler/run-search.bat) script in [rabota.by-crawler folder](rabota.by-crawler).

## Crawler for [Onlíner](https://catalog.onliner.by/) (CPU catalog, looking for AM4 CPUs)

Check [OnlinerByCpuCrawler](onliner.by-crawler/src/main/java/by/andd3dfx/onliner/crawler/OnlinerByCpuCrawler.java) for details.
It reads the JSON-LD `ItemList` from catalog pages (filters: `socket_cpu[0]=am4`, `price[from]=1`).

To run — use [run-search](onliner.by-crawler/run-search.bat) in the [onliner.by-crawler](onliner.by-crawler) folder after `mvn package` (output JSON path and optional args are set in the script).

## Crawler for dating site [tabor.ru](https://tabor.ru)

Check [TaborRuWebCrawler](tabor.ru-crawler/src/main/java/by/andd3dfx/tabor/crawler/TaborRuWebCrawler.java) for details.
It searches women profiles in Minsk (age configurable; defaults 25–45, [`01-run-search.bat`](tabor.ru-crawler/01-run-search.bat) uses 30–45) that have a cover photo, opens each profile, and downloads profile details & that photo.
More details: [tabor.ru-crawler/README.md](tabor.ru-crawler/README.md).

To run — use [01-run-search](tabor.ru-crawler/01-run-search.bat) in the [tabor.ru-crawler](tabor.ru-crawler) folder after `mvn package`
(output: `profiles.json`, `photos/`, log file `tabor-crawler.log`).

Args: `outputJson [pagesCap] [delayMs] [minAge] [maxAge]` — e.g. `profiles.json -1 250 30 45`.

Local dashboard: [02-run-dashboard](tabor.ru-crawler/02-run-dashboard.bat) → http://localhost:8080  
Stop: [03-stop-dashboard](tabor.ru-crawler/03-stop-dashboard.bat) (or Ctrl+C).

## Video with description of the project

[![YouTube link](https://markdown-videos-api.jorgenkh.no/url?url=https%3A%2F%2Fyoutu.be%2F4qxvkALcWjQ)](https://youtu.be/4qxvkALcWjQ)
