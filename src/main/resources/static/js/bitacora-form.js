/* Formulario de la bitácora del cuidador: muestra el medicamento solo cuando aplica y prepara las correcciones (RN-06). */
(function () {
    const form = document.getElementById('bitacora');
    if (!form) return;

    const grupoMed = document.getElementById('grupoMedicamento');
    const campoCorrige = document.getElementById('corrigeA');
    const aviso = document.getElementById('avisoCorreccion');
    const horaAviso = document.getElementById('horaCorreccion');

    function actualizarTipo() {
        const tipo = form.querySelector('input[name="tipo"]:checked');
        const esMed = tipo && tipo.value === 'MEDICAMENTO';
        grupoMed.classList.toggle('d-none', !esMed);
        grupoMed.querySelector('select').disabled = !esMed;
        // HU-15: solo una novedad se puede marcar como urgente
        const grupoUrg = document.getElementById('grupoUrgente');
        if (grupoUrg) {
            const esNovedad = tipo && tipo.value === 'NOVEDAD';
            grupoUrg.classList.toggle('d-none', !esNovedad);
            if (!esNovedad) document.getElementById('urgente').checked = false;
        }
    }
    form.querySelectorAll('input[name="tipo"]').forEach(function (r) { r.addEventListener('change', actualizarTipo); });
    actualizarTipo();

    document.querySelectorAll('.corregir').forEach(function (b) {
        b.addEventListener('click', function () {
            campoCorrige.value = b.dataset.id;
            horaAviso.textContent = b.dataset.hora;
            aviso.classList.remove('d-none');
            form.scrollIntoView({ behavior: 'smooth', block: 'start' });
            document.getElementById('descripcion').focus();
        });
    });
    document.getElementById('quitarCorreccion').addEventListener('click', function () {
        campoCorrige.value = '';
        aviso.classList.add('d-none');
    });
}());
