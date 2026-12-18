const canResolve = (name) => {
  try {
    require.resolve(name);
    return true;
  } catch {
    return false;
  }
};

module.exports = ({ config }) => {
  const plugins = [...(config.plugins ?? [])].filter((entry) => {
    const name = Array.isArray(entry) ? entry[0] : entry;
    if (typeof name !== 'string') return true;
    if (name.startsWith('./') || name.startsWith('../')) return true;
    return canResolve(name);
  });

  // MapLibre is the Google Maps replacement. It does not require a Google API key.
  if (
    canResolve('@maplibre/maplibre-react-native') &&
    !plugins.some((plugin) =>
      (Array.isArray(plugin) ? plugin[0] : plugin) === '@maplibre/maplibre-react-native'
    )
  ) {
    plugins.push('@maplibre/maplibre-react-native');
  }

  return {
    ...config,
    plugins,
    extra: {
      ...(config.extra ?? {}),
      eas: {
        ...(config.extra?.eas ?? {}),
        projectId: process.env.EXPO_PUBLIC_EAS_PROJECT_ID ?? config.extra?.eas?.projectId,
      },
    },
  };
};
