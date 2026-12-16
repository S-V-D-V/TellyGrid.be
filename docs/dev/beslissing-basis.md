# Beslissing: waarop bouwen we de Vlaamse tv-gids?

Minimumeis van Steve (16 december 2026): CleanYourTV blijft op de tv, want het werkt perfect. Er moet een tv-gids bij komen, en vanuit die gids moet je de apps kunnen starten.

## Opties

| | A. TellyGrid-fork | B. CleanYourTV-add-on op basis van TV Hub | C. Upstream-PR naar TV Hub |
|---|---|---|---|
| Wat | Een volledige launcher met gids, die CleanYourTV vervangt | Een eigen app met een kaart in de dock van CleanYourTV. Gids voor de 13 zenders, OK opent de app | De `tvg-app`-uitbreiding generiek voorstellen aan TV Hub. De Vlaamse lijst blijft bij ons |
| Behoudt CleanYourTV | **nee**, of beide launchers botsen | **ja** | ja |
| Licentie | **geen** (upstream zonder licentie) | **MIT** | MIT |
| Codebasis | 8,5k regels Compose, VK-gericht | 3,7k regels Views, klein, regio-neutraal | idem B |
| Gids | tijdraster, zoeken, filters, herinneringen | tijdraster, nu/straks, favorieten, zoeken | idem B |
| Zender → app | `ProviderHandoff` + `channelUri` | `tvg-app` op een M3U-regel (dit prototype) | idem B, na review |
| Extra | Home-rijen uit `TvContract`, Home-knop vervangen | module-kaart in de dock | |
| Risico | licentie, alpha-stabiliteit, toegankelijkheidsdienst voor de Home-knop | weinig. De deeplinks voor VTM en Play moeten op het toestel getest worden | review-tempo, scope |

Bronnen: [Gemini-vergelijking](../research/gemini/2026-12-16-cleanyourtv-vergelijking.md), [codekaart TellyGrid](upstream-codemap.md), [deeplinks uit de APK's](../research/apk-analyse/2026-12-16-deeplinks.md).

Gecontroleerd door Claude:
- De licenties: TellyGrid heeft geen licentie, cleanyourtv en TV Hub zijn MIT.
- Het precedent Salon (PR #3371). De maintainer weigert nieuwe netwerk-add-ons in de repo, maar verwelkomt een eigen repo met een vermelding in `SHOWCASE.md` (PR #3410 is gemerged).

## Aanbeveling

**B, de CleanYourTV-add-on.** Daarna eventueel C als bonus.

- B voldoet aan de minimumeis zonder de launcher te vervangen die al goed werkt.
- B is juridisch zuiver (MIT) en kleiner om te onderhouden.
- De publicatieroute is bekend: een eigen repo plus een vermelding in `SHOWCASE.md` van cleanyourtv.
- A blijft nuttig als referentie. Een aantal stukken zijn herbruikbaar: de zendertabel, de gids-pipeline naar GitHub Pages en de testlijst voor het toestel.
- A is enkel interessant als Steve CleanYourTV toch wil vervangen door een launcher met de gids op Home. Ook dan blijft het licentieprobleem.

Beide sporen zijn vannacht als prototype gebouwd. Zie `START-HIER.md` voor de branches, de CI-builds en de APK's.
