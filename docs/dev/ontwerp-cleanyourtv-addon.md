# Ontwerp: Vlaamse tv-gids als CleanYourTV-add-on (op basis van TV Hub)

Doel: CleanYourTV blijft de launcher, want die werkt al goed. Daarnaast komt een add-on met een gids voor de 13 Vlaamse zenders. OK op een zender opent VRT MAX, VTM GO of Play. Dat is de minimumeis.

## Waarom TV Hub als basis

- [TV Hub](https://github.com/Gathin23/cleanyourtv/tree/main/addons/tv-hub) is een add-on van CleanYourTV met een **MIT-licentie**, 3,7k regels Kotlin met Android Views. (gemeten)
- Het heeft al een XMLTV-gids (ook `.xml.gz`, gestreamd geparsed), nu/straks, favorieten, zoeken, recent bekeken en een module-kaart voor de dock van CleanYourTV.
- Wat ontbreekt: een zender die een **app** opent in plaats van een stream af te spelen. TV Hub toont streaming-apps nu enkel als snelkoppeling, zonder gids.

## Datavorm

Een app-zender is een M3U-regel met een extra attribuut. Er is geen nieuw bronformaat nodig:

```m3u
#EXTM3U url-tvg="https://s-v-d-v.github.io/TellyGrid.be/guide.xml"
#EXTINF:-1 tvg-id="VRT1.be" tvg-chno="2" tvg-logo="…" group-title="VRT" tvg-app="be.vrt.vrtnu",VRT 1
https://www.vrt.be/vrtmax/livestream/video/vrt1/
#EXTINF:-1 tvg-id="VTM.be" tvg-chno="1" group-title="VTM" tvg-app="be.vmma.vtm.zenderapp",VTM
app://be.vmma.vtm.zenderapp
```

- `RawChannel` en `StreamRef` krijgen `app: String?`, het pakket dat de zender opent.
- `M3uParser` leest `tvg-app`. Een URL `app://<pakket>` betekent: geen deeplink, open het startscherm van de app.
- Afspelen wordt een keuze op één plaats: is `app` gezet, dan volgt de app-route, anders de Media3-speler zoals nu.
- App-route:
  1. `ACTION_VIEW` met de URL en `setPackage(app)`, als `resolveActivity` die vindt.
  2. Anders het startscherm van de app (`getLeanbackLaunchIntentForPackage`).
  3. Anders een melding "Installeer VTM GO".
- Een zender kan meerdere apps hebben, zoals een gewone zender meerdere streams heeft. De volgorde is dan de terugvalvolgorde.
- `<queries>` in het manifest: `be.vrt.vrtnu`, `be.vmma.vtm.zenderapp`, `be.goplay.app` en `be.goplay.app.tv`, plus een `<intent>`-query voor `ACTION_VIEW https` (package visibility).

## Vlaamse standaardinstelling

- Bij de eerste start zijn twee bronnen al ingevuld:
  - de M3U-zenderlijst `https://s-v-d-v.github.io/TellyGrid.be/flanders.m3u`;
  - de gids, die de lijst zelf aanwijst via `url-tvg`.
- Het welkomstscherm van TV Hub mag blijven, maar slaat de keuze van bronnen over.
- `flanders.m3u` wordt gegenereerd uit dezelfde tabel als de zenderlijst van de gids (`epg/flanders.channels.xml`, uitgebreid met nummer, app en link). Er is één bron van waarheid.
- Nederlandse teksten, waar dat goedkoop kan.

## Upstream

De `tvg-app`-uitbreiding is generiek. Pluto TV, Tubi en dergelijke kunnen ermee werken in elk land. Ze is dus een kandidaat voor een PR naar TV Hub. De Vlaamse zenderlijst blijft van ons.

## Vergelijking

Zie `docs/dev/beslissing-basis.md`.
