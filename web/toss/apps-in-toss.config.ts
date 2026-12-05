import { defineConfig } from '@apps-in-toss/web-framework/config';

export default defineConfig({
  appName: '26-floors-down',
  navigationBar: { transparentBackground: true, withBackButton: false, withTitle: false },
  webView: { mediaPlaybackRequiresUserAction: false, bounces: false, overScrollMode: 'never', pullToRefreshEnabled: false },
  permissions: [],
  webBundleDir: 'dist',
});
