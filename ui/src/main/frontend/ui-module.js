// Lives in src/main/frontend of the ui module, so it is only found when that
// module is the project folder of Vaadin
window.uiModuleLoaded = true;
document.documentElement.setAttribute('data-ui-module', 'loaded');
