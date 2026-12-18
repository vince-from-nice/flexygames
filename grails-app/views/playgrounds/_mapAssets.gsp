<%-- OpenLayers 5.3.0, pinned to a commit of openlayers/openlayers.github.io so the files cannot change. --%>
    <g:set var="olBase"
        value="https://cdn.jsdelivr.net/gh/openlayers/openlayers.github.io@4eccf2cf93856a69c7c982df04ae8b91b43aac52/en/v5.3.0" />
    <link rel="stylesheet" href="${olBase}/css/ol.css"
        integrity="sha384-C7SzZySesoxngSK5V0BaD1DUap0LPZGWZpnXQGoIwvBXFc8G21y4s1QYvyr84FNa" crossorigin="anonymous" />
    <link rel="stylesheet" href="${resource(dir:'css',file:'openlayers-popup.css')}" />
    <script src="${olBase}/build/ol.js"
        integrity="sha384-iQkGyyH4ioz3m+maM3s9MX1Oq67mACa4B9Z3ovUv3Sv37LJ96fx3WnZfLoiC3Wfl"
        crossorigin="anonymous"></script>
    <script
        src="${resource(dir:'js',file:'playground-map.js')}?v=${fx.fileVersion(path: '/js/playground-map.js')}"></script>