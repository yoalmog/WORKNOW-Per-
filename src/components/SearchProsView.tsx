import { useEffect, useMemo, useRef, useState } from 'react';
import L from 'leaflet';
import {
  ArrowLeft,
  ArrowUpDown,
  ChevronRight,
  Crosshair,
  MapPin,
  Scale,
  Search,
  SlidersHorizontal,
} from 'lucide-react';
import {
  CATEGORIES,
  CITY_OPTIONS,
  COPY,
  CUSCO_CENTER,
  DISTRICT_COORDS,
  DISTRICTS_BY_CITY,
  haversineKm,
} from '../data/worknowData';
import type { CategoryKey, Locale, Provider } from '../types/database';
import { AvailableBadge, Button, ProviderAvatar, RatingInline } from './ui';

type SortKey = 'distance' | 'rating' | 'jobs';

type Props = {
  locale: Locale;
  providers: Provider[];
  city: string;
  cityCenter?: [number, number];
  onBack: () => void;
  onSelectProvider: (provider: Provider) => void;
  onCityChange?: (nextCity: string) => void;
  compareIds?: string[];
  onToggleCompare?: (proId: string) => void;
};

type ProviderWithDistance = Provider & {
  computedDistrict: string;
  computedDistanceKm: number;
  computedDistanceLabel: string;
};

const QUICK_RADIUS_KM = [2, 3, 5, 10, 15];

export function SearchProsView({
  locale,
  providers,
  city,
  cityCenter = CUSCO_CENTER,
  onBack,
  onSelectProvider,
  onCityChange,
  compareIds = [],
  onToggleCompare,
}: Props) {
  const t = (k: string) => COPY[locale][k] ?? COPY.es[k] ?? k;
  const isRtl = locale === 'he';
  const [viewMode, setViewMode] = useState<'map' | 'list'>('map');
  const [query, setQuery] = useState('');
  const [showFilters, setShowFilters] = useState(true);
  const [catFilter, setCatFilter] = useState<CategoryKey | 'all'>('all');
  const [districtFilter, setDistrictFilter] = useState<string>('all');
  const [maxDist, setMaxDist] = useState<number>(15);
  const [minRating, setMinRating] = useState<number>(0);
  const [sortBy, setSortBy] = useState<SortKey>('distance');
  const [selectedId, setSelectedId] = useState<string>(providers[1]?.id ?? providers[0]?.id ?? '');

  const mapContainerRef = useRef<HTMLDivElement | null>(null);
  const mapRef = useRef<L.Map | null>(null);
  const markersRef = useRef<L.LayerGroup | null>(null);
  const radiusCircleRef = useRef<L.Circle | null>(null);

  const isLima = city.toLowerCase().includes('lima');
  const districts = DISTRICTS_BY_CITY[city] ?? DISTRICTS_BY_CITY['Cusco, Perú'];

  // Reset selected district when city switches between Cusco and Lima
  useEffect(() => {
    setDistrictFilter('all');
  }, [city]);

  const originCenter: [number, number] = useMemo(() => {
    if (districtFilter !== 'all' && DISTRICT_COORDS[districtFilter]) {
      return DISTRICT_COORDS[districtFilter];
    }
    return cityCenter;
  }, [districtFilter, cityCenter]);

  const enrichedProviders = useMemo<ProviderWithDistance[]>(() => {
    return providers.map((p) => {
      const coords = isLima ? p.limaCoordinates : p.coordinates;
      const distKm = haversineKm(originCenter, [coords.latitude, coords.longitude]);
      const rounded = Number(distKm.toFixed(1));
      const computedDistrict = isLima ? p.limaDistrict ?? p.district : p.district;
      return {
        ...p,
        computedDistrict,
        computedDistanceKm: rounded,
        computedDistanceLabel: `${rounded.toFixed(1)} km`,
      };
    });
  }, [providers, isLima, originCenter]);

  const filtered = useMemo(() => {
    const q = query.trim().toLowerCase();
    const list = enrichedProviders.filter((p) => {
      if (catFilter !== 'all' && p.categoryKey !== catFilter) return false;
      if (districtFilter !== 'all' && p.computedDistrict !== districtFilter) return false;
      if (p.computedDistanceKm > maxDist) return false;
      if (p.rating < minRating) return false;
      if (!q) return true;
      return `${p.name} ${p.trade} ${p.computedDistrict} ${p.categories.join(' ')}`
        .toLowerCase()
        .includes(q);
    });

    return list.sort((a, b) => {
      if (sortBy === 'rating') {
        return b.rating - a.rating || a.computedDistanceKm - b.computedDistanceKm;
      }
      if (sortBy === 'jobs') {
        return b.jobs - a.jobs || a.computedDistanceKm - b.computedDistanceKm;
      }
      return a.computedDistanceKm - b.computedDistanceKm;
    });
  }, [enrichedProviders, query, catFilter, districtFilter, maxDist, minRating, sortBy]);

  const selectedPro = filtered.find((p) => p.id === selectedId) ?? filtered[0] ?? null;

  const activeFilterCount =
    (catFilter !== 'all' ? 1 : 0) +
    (districtFilter !== 'all' ? 1 : 0) +
    (maxDist < 15 ? 1 : 0) +
    (minRating > 0 ? 1 : 0) +
    (sortBy !== 'distance' ? 1 : 0);

  // Initialize Leaflet map
  useEffect(() => {
    if (viewMode !== 'map' || !mapContainerRef.current) return;
    if (mapRef.current) {
      mapRef.current.setView(originCenter, districtFilter === 'all' ? 13 : 14, { animate: true });
      return;
    }

    const map = L.map(mapContainerRef.current, {
      center: originCenter,
      zoom: 13,
      zoomControl: false,
    });

    L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png', {
      attribution: '&copy; OpenStreetMap',
      maxZoom: 19,
    }).addTo(map);

    markersRef.current = L.layerGroup().addTo(map);
    mapRef.current = map;

    return () => {
      map.remove();
      mapRef.current = null;
      markersRef.current = null;
      radiusCircleRef.current = null;
    };
  }, [viewMode]);

  // Smoothly pan when city or district origin changes
  useEffect(() => {
    const map = mapRef.current;
    if (!map || viewMode !== 'map') return;
    const zoom = maxDist <= 2 ? 14 : maxDist <= 4 ? 13 : 12;
    map.setView(originCenter, districtFilter !== 'all' ? Math.max(zoom, 13) : zoom, {
      animate: true,
    });
  }, [originCenter, viewMode, maxDist, districtFilter]);

  // Update radius circle + markers
  useEffect(() => {
    const group = markersRef.current;
    const map = mapRef.current;
    if (!group || !map || viewMode !== 'map') return;

    group.clearLayers();

    if (radiusCircleRef.current) {
      radiusCircleRef.current.remove();
      radiusCircleRef.current = null;
    }

    if (maxDist < 15 || districtFilter !== 'all') {
      radiusCircleRef.current = L.circle(originCenter, {
        radius: maxDist * 1000,
        color: '#C2410C',
        weight: 1.8,
        dashArray: '6 5',
        fillColor: '#EA580C',
        fillOpacity: 0.08,
      }).addTo(map);
    }

    const userIcon = L.divIcon({
      className: 'wn-user-dot',
      html: `<div style="width:18px;height:18px;border-radius:9999px;background:#F59E0B;border:3px solid #FFFFFF;box-shadow:0 2px 8px rgba(0,0,0,0.28);"></div>`,
      iconSize: [18, 18],
      iconAnchor: [9, 9],
    });
    L.marker(originCenter, { icon: userIcon }).addTo(group);

    filtered.forEach((pro) => {
      const coords = isLima ? pro.limaCoordinates : pro.coordinates;
      const active = pro.id === selectedPro?.id;
      const symbol =
        pro.categoryKey === 'electricity'
          ? '⚡'
          : pro.categoryKey === 'plumbing'
            ? '🔧'
            : pro.categoryKey === 'painting'
              ? '🖌'
              : '🔨';
      const bg = active ? '#EA580C' : '#C2410C';
      const size = active ? 44 : 38;
      const ring = active ? '4px solid #FFFFFF' : '2px solid #FFFFFF';
      const pinIcon = L.divIcon({
        className: 'wn-pro-pin',
        html: `<div style="width:${size}px;height:${size}px;border-radius:9999px;background:${bg};border:${ring};box-shadow:0 6px 16px rgba(67,20,7,0.35);display:flex;align-items:center;justify-content:center;color:#fff;font-size:${active ? 18 : 15}px;cursor:pointer;">${symbol}</div>`,
        iconSize: [size, size],
        iconAnchor: [size / 2, size / 2],
      });

      const marker = L.marker([coords.latitude, coords.longitude], {
        icon: pinIcon,
      }).addTo(group);

      marker.on('click', () => {
        setSelectedId(pro.id);
      });
    });
  }, [filtered, selectedPro?.id, viewMode, originCenter, isLima, maxDist, districtFilter]);

  const resetFilters = () => {
    setQuery('');
    setCatFilter('all');
    setDistrictFilter('all');
    setMaxDist(15);
    setMinRating(0);
    setSortBy('distance');
  };

  return (
    <div className="flex flex-col gap-4">
      <div className="rounded-[20px] bg-[var(--wn-surface)] border border-[var(--wn-outline-variant)]/40 p-4 shadow-[var(--wn-shadow-sm)] space-y-3.5">
        {/* Top Row: Back, Title, City Switcher, Filter Button */}
        <div className="flex flex-wrap items-center justify-between gap-2">
          <div className="flex items-center gap-2">
            <button
              type="button"
              onClick={onBack}
              aria-label={t('back')}
              className="w-9 h-9 rounded-full inline-flex items-center justify-center text-[var(--wn-ink)] hover:bg-[var(--wn-surface-low)] cursor-pointer"
            >
              <ArrowLeft className={`w-5 h-5 ${isRtl ? 'rotate-180' : ''}`} />
            </button>
            <h1 className="font-display text-[20px] font-bold text-[var(--wn-ink)]">
              {t('searchPros')}
            </h1>
          </div>

          <div className="flex items-center gap-2">
            {onCityChange && (
              <div className="inline-flex rounded-full bg-[var(--wn-surface-low)] p-0.5 border border-[var(--wn-outline-variant)]/40">
                {CITY_OPTIONS.map((c) => {
                  const active = c.label === city;
                  return (
                    <button
                      key={c.key}
                      type="button"
                      onClick={() => onCityChange(c.label)}
                      className={`px-3 py-1 rounded-full text-xs font-semibold transition cursor-pointer ${
                        active
                          ? 'bg-[var(--wn-primary)] text-[var(--wn-on-primary)]'
                          : 'text-[var(--wn-ink-variant)] hover:text-[var(--wn-ink)]'
                      }`}
                    >
                      {c.label.split(',')[0]}
                    </button>
                  );
                })}
              </div>
            )}

            <button
              type="button"
              onClick={() => setShowFilters((v) => !v)}
              aria-label="Filters"
              className={`relative w-9 h-9 rounded-full inline-flex items-center justify-center transition cursor-pointer ${
                showFilters
                  ? 'bg-[var(--wn-secondary-container)] text-[var(--wn-primary)]'
                  : 'text-[var(--wn-ink)] hover:bg-[var(--wn-surface-low)]'
              }`}
            >
              <SlidersHorizontal className="w-5 h-5" />
              {activeFilterCount > 0 && (
                <span className="absolute -top-0.5 -end-0.5 min-w-[17px] h-[17px] px-1 rounded-full bg-[var(--wn-primary)] text-[var(--wn-on-primary)] text-[10px] font-bold flex items-center justify-center tabular-nums">
                  {activeFilterCount}
                </span>
              )}
            </button>
          </div>
        </div>

        {/* Search Input */}
        <div className="flex items-center rounded-full bg-[var(--wn-surface-low)] border border-[var(--wn-outline-variant)]/40 px-4 py-2.5 focus-within:ring-2 focus-within:ring-[var(--wn-primary)]">
          <input
            type="search"
            value={query}
            onChange={(e) => setQuery(e.target.value)}
            placeholder={t('searchCategoryPlaceholder')}
            className="flex-1 bg-transparent border-0 p-0 text-sm text-[var(--wn-ink)] placeholder:text-[var(--wn-ink-variant)] focus:outline-none"
          />
          <Search className="w-4 h-4 text-[var(--wn-primary)] shrink-0" />
        </div>

        {/* Always-accessible District Chips */}
        <div className="flex items-center gap-2 overflow-x-auto pb-1">
          <MapPin className="w-4 h-4 text-[var(--wn-primary)] shrink-0" />
          <button
            type="button"
            onClick={() => setDistrictFilter('all')}
            className={`px-3 py-1.5 rounded-full text-xs font-semibold whitespace-nowrap transition cursor-pointer ${
              districtFilter === 'all'
                ? 'bg-[var(--wn-primary)] text-[var(--wn-on-primary)]'
                : 'bg-[var(--wn-surface-low)] text-[var(--wn-ink-variant)] hover:bg-[var(--wn-surface-mid)]'
            }`}
          >
            {t('allDistricts')}
          </button>
          {districts.map((dist) => (
            <button
              key={dist}
              type="button"
              onClick={() => setDistrictFilter((prev) => (prev === dist ? 'all' : dist))}
              className={`px-3 py-1.5 rounded-full text-xs font-semibold whitespace-nowrap transition cursor-pointer ${
                districtFilter === dist
                  ? 'bg-[var(--wn-primary)] text-[var(--wn-on-primary)]'
                  : 'bg-[var(--wn-surface-low)] text-[var(--wn-ink-variant)] hover:bg-[var(--wn-surface-mid)]'
              }`}
            >
              {dist}
            </button>
          ))}
        </div>

        {/* Advanced Category + Radius + Rating + Sort Filter Drawer */}
        {showFilters && (
          <div className="rounded-[14px] bg-[var(--wn-surface-low)] p-3.5 space-y-3.5 border border-[var(--wn-outline-variant)]/30">
            {/* Categories */}
            <div className="flex flex-wrap gap-1.5">
              <button
                type="button"
                onClick={() => setCatFilter('all')}
                className={`px-3 py-1 rounded-full text-xs font-semibold cursor-pointer ${
                  catFilter === 'all'
                    ? 'bg-[var(--wn-primary)] text-[var(--wn-on-primary)]'
                    : 'bg-[var(--wn-surface)] text-[var(--wn-ink-variant)]'
                }`}
              >
                {t('allCategories')}
              </button>
              {CATEGORIES.map((c) => (
                <button
                  key={c.key}
                  type="button"
                  onClick={() => setCatFilter(c.key)}
                  className={`px-3 py-1 rounded-full text-xs font-semibold cursor-pointer ${
                    catFilter === c.key
                      ? 'bg-[var(--wn-primary)] text-[var(--wn-on-primary)]'
                      : 'bg-[var(--wn-surface)] text-[var(--wn-ink-variant)]'
                  }`}
                >
                  {c.name[locale]}
                </button>
              ))}
            </div>

            {/* Radius Slider + Quick Chips */}
            <div className="grid sm:grid-cols-2 gap-3.5 text-xs">
              <div className="space-y-2">
                <div className="flex justify-between font-semibold text-[var(--wn-ink)]">
                  <span>{t('radiusKm')}</span>
                  <span className="font-mono-num text-[var(--wn-primary)]">
                    {maxDist >= 15 ? '15+ km' : `${maxDist} km`}
                  </span>
                </div>
                <input
                  type="range"
                  min={1}
                  max={15}
                  step={0.5}
                  value={maxDist}
                  onChange={(e) => setMaxDist(Number(e.target.value))}
                  className="w-full accent-[#C2410C]"
                />
                <div className="flex flex-wrap gap-1">
                  {QUICK_RADIUS_KM.map((km) => (
                    <button
                      key={km}
                      type="button"
                      onClick={() => setMaxDist(km)}
                      className={`px-2.5 py-0.5 rounded-full font-mono-num text-[11px] font-semibold cursor-pointer ${
                        maxDist === km
                          ? 'bg-[var(--wn-secondary-container)] text-[var(--wn-primary)]'
                          : 'bg-[var(--wn-surface)] text-[var(--wn-ink-variant)]'
                      }`}
                    >
                      {km === 15 ? '15+' : `${km} km`}
                    </button>
                  ))}
                </div>
              </div>

              {/* Min Rating + Sort By */}
              <div className="space-y-2.5">
                <div className="space-y-1.5">
                  <div className="font-semibold text-[var(--wn-ink)]">{t('minRating')}</div>
                  <div className="flex flex-wrap gap-1.5">
                    {[0, 4.5, 4.8].map((r) => (
                      <button
                        key={r}
                        type="button"
                        onClick={() => setMinRating(r)}
                        className={`px-3 py-1 rounded-full font-semibold cursor-pointer ${
                          minRating === r
                            ? 'bg-[var(--wn-primary)] text-[var(--wn-on-primary)]'
                            : 'bg-[var(--wn-surface)] text-[var(--wn-ink-variant)]'
                        }`}
                      >
                        {r === 0 ? t('allCategories') : `${r}+ ★`}
                      </button>
                    ))}
                  </div>
                </div>

                <div className="space-y-1.5">
                  <div className="font-semibold text-[var(--wn-ink)] inline-flex items-center gap-1">
                    <ArrowUpDown className="w-3.5 h-3.5 text-[var(--wn-primary)]" />
                    <span>{t('sortBy')}</span>
                  </div>
                  <div className="flex flex-wrap gap-1.5">
                    {(
                      [
                        ['distance', t('sortNearest')],
                        ['rating', t('sortRating')],
                        ['jobs', t('sortJobs')],
                      ] as Array<[SortKey, string]>
                    ).map(([key, label]) => (
                      <button
                        key={key}
                        type="button"
                        onClick={() => setSortBy(key)}
                        className={`px-3 py-1 rounded-full font-semibold cursor-pointer ${
                          sortBy === key
                            ? 'bg-[var(--wn-primary)] text-[var(--wn-on-primary)]'
                            : 'bg-[var(--wn-surface)] text-[var(--wn-ink-variant)]'
                        }`}
                      >
                        {label}
                      </button>
                    ))}
                  </div>
                </div>
              </div>
            </div>

            {activeFilterCount > 0 && (
              <div className="flex justify-end">
                <button
                  type="button"
                  onClick={resetFilters}
                  className="text-xs font-semibold text-[var(--wn-primary)] hover:underline cursor-pointer"
                >
                  {t('resetFilters')}
                </button>
              </div>
            )}
          </div>
        )}

        {/* Map / List Switcher */}
        <div
          role="tablist"
          className="grid grid-cols-2 gap-1.5 rounded-full bg-[var(--wn-surface-low)] p-1"
        >
          <button
            type="button"
            role="tab"
            aria-selected={viewMode === 'map'}
            onClick={() => setViewMode('map')}
            className={`py-2 rounded-full text-xs font-semibold transition cursor-pointer ${
              viewMode === 'map'
                ? 'bg-[var(--wn-primary)] text-[var(--wn-on-primary)] shadow-sm'
                : 'text-[var(--wn-ink-variant)] hover:text-[var(--wn-ink)]'
            }`}
          >
            {t('mapTab')}
          </button>
          <button
            type="button"
            role="tab"
            aria-selected={viewMode === 'list'}
            onClick={() => setViewMode('list')}
            className={`py-2 rounded-full text-xs font-semibold transition cursor-pointer ${
              viewMode === 'list'
                ? 'bg-[var(--wn-primary)] text-[var(--wn-on-primary)] shadow-sm'
                : 'text-[var(--wn-ink-variant)] hover:text-[var(--wn-ink)]'
            }`}
          >
            {t('listTab')}
          </button>
        </div>
      </div>

      {/* Results Count */}
      <div className="flex items-center justify-between px-1 text-xs text-[var(--wn-ink-variant)]">
        <span className="tabular-nums">
          {filtered.length} {t('prosNearYou')}
          {districtFilter !== 'all' ? ` • ${districtFilter}` : ` • ${city.split(',')[0]}`}
        </span>
        {activeFilterCount > 0 && (
          <span className="font-semibold text-[var(--wn-primary)] tabular-nums">
            {activeFilterCount} {t('activeFilters')}
          </span>
        )}
      </div>

      {filtered.length === 0 ? (
        <div className="rounded-[20px] bg-[var(--wn-surface)] border border-[var(--wn-outline-variant)]/40 p-10 text-center space-y-3 shadow-[var(--wn-shadow-sm)]">
          <p className="text-sm text-[var(--wn-ink-variant)]">{t('noProsMatch')}</p>
          <Button variant="secondary" onClick={resetFilters}>
            {t('resetFilters')}
          </Button>
        </div>
      ) : viewMode === 'map' ? (
        <div className="relative rounded-[20px] overflow-hidden border border-[var(--wn-outline-variant)]/40 shadow-[var(--wn-shadow-md)] bg-[var(--wn-surface-variant)]">
          <div ref={mapContainerRef} className="h-[460px] w-full" />

          <button
            type="button"
            onClick={() => mapRef.current?.setView(originCenter, 13, { animate: true })}
            aria-label="Center map"
            className="absolute bottom-32 end-4 z-[400] w-11 h-11 rounded-full bg-[var(--wn-primary)] text-[var(--wn-on-primary)] shadow-[var(--wn-shadow-md)] flex items-center justify-center hover:bg-[var(--wn-primary-container)] cursor-pointer"
          >
            <Crosshair className="w-5 h-5" />
          </button>

          {selectedPro && (
            <div className="absolute inset-x-3 bottom-3 z-[400]">
              <button
                type="button"
                onClick={() => onSelectProvider(selectedPro)}
                className="w-full rounded-[16px] bg-[var(--wn-surface)] p-3.5 shadow-[var(--wn-shadow-lg)] border border-[var(--wn-outline-variant)]/40 flex items-center gap-3 text-start hover:bg-[var(--wn-surface-low)] transition cursor-pointer"
              >
                <ProviderAvatar provider={selectedPro} size={54} />
                <div className="flex-1 min-w-0">
                  <div className="flex items-center justify-between gap-2">
                    <div className="font-semibold text-[15px] text-[var(--wn-ink)] truncate">
                      {selectedPro.name}
                    </div>
                    <span className="font-mono-num text-xs font-semibold text-[var(--wn-primary)] shrink-0">
                      {selectedPro.computedDistanceLabel}
                    </span>
                  </div>
                  <div className="text-xs text-[var(--wn-ink-variant)] truncate">
                    {selectedPro.trade} • {selectedPro.computedDistrict}
                  </div>
                  <div className="mt-1">
                    <RatingInline
                      rating={selectedPro.rating}
                      count={selectedPro.reviewCount}
                      reviewsLabel={t('reviews')}
                    />
                  </div>
                </div>
                <ChevronRight
                  className={`w-5 h-5 text-[var(--wn-ink-variant)] shrink-0 ${isRtl ? 'rotate-180' : ''}`}
                />
              </button>
            </div>
          )}
        </div>
      ) : (
        <div className="grid gap-3 md:grid-cols-2">
          {filtered.map((pro) => {
            const isComparing = compareIds.includes(pro.id);
            return (
              <div
                key={pro.id}
                role="button"
                tabIndex={0}
                onClick={() => onSelectProvider(pro)}
                onKeyDown={(e) => {
                  if (e.key === 'Enter' || e.key === ' ') {
                    e.preventDefault();
                    onSelectProvider(pro);
                  }
                }}
                className="w-full rounded-[16px] bg-[var(--wn-surface)] p-4 border border-[var(--wn-outline-variant)]/40 shadow-[var(--wn-shadow-sm)] flex items-center gap-3.5 text-start hover:bg-[var(--wn-surface-low)] transition cursor-pointer"
              >
                <ProviderAvatar provider={pro} size={56} />
                <div className="flex-1 min-w-0 space-y-1">
                  <div className="flex items-center justify-between gap-2">
                    <h2 className="font-semibold text-[15px] text-[var(--wn-ink)] truncate">
                      {pro.name}
                    </h2>
                    <span className="font-mono-num text-xs font-semibold text-[var(--wn-primary)] shrink-0">
                      {pro.computedDistanceLabel}
                    </span>
                  </div>
                  <p className="text-xs text-[var(--wn-ink-variant)] truncate">
                    {pro.trade} • {pro.computedDistrict}
                  </p>
                  <div className="flex items-center justify-between gap-2 pt-0.5 flex-wrap">
                    <RatingInline rating={pro.rating} count={pro.reviewCount} />
                    <div className="flex items-center gap-1.5">
                      {onToggleCompare && (
                        <button
                          type="button"
                          onClick={(e) => {
                            e.stopPropagation();
                            onToggleCompare(pro.id);
                          }}
                          className={`h-6 px-2 rounded-full text-[11px] font-semibold inline-flex items-center gap-1 transition cursor-pointer ${
                            isComparing
                              ? 'bg-[var(--wn-primary)] text-white'
                              : 'bg-[var(--wn-surface-low)] text-[var(--wn-ink-variant)] hover:text-[var(--wn-primary)]'
                          }`}
                        >
                          <Scale className="w-3 h-3" />
                          {t('compareLabel')}
                        </button>
                      )}
                      <AvailableBadge label={t('available')} />
                    </div>
                  </div>
                </div>
              </div>
            );
          })}
        </div>
      )}
    </div>
  );
}
