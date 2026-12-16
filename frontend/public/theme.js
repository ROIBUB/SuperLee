// Applies the saved theme before the first paint
(function () {
  var saved = localStorage.getItem('superlee-theme');
  var dark = saved === 'dark' || (saved === 'system' && matchMedia('(prefers-color-scheme: dark)').matches);
  document.documentElement.classList.toggle('dark', dark);
})();
