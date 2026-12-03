/* 3D team map: one glowing node per employee, coloured by department. */
window.EMS = window.EMS || {};

(function () {
  const PALETTE = {
    "Engineering": "#2ec4b6",
    "Human Resources": "#ffc857",
    "Finance": "#7aa2ff",
    "Sales": "#ff8fa3",
    "Design": "#c39bff",
    "Support": "#8be28b",
    "Operations": "#ffa86b"
  };

  window.EMS.deptColor = function (dept) {
    if (PALETTE[dept]) return PALETTE[dept];
    let h = 0;
    for (const ch of String(dept || "")) h = (h * 31 + ch.charCodeAt(0)) % 360;
    return "hsl(" + h + ", 70%, 68%)";
  };

  const canvas = document.getElementById("scene");
  if (!canvas || !window.THREE) {
    window.EMS.updateScene = function () {};
    return;
  }

  const reduceMotion = window.matchMedia("(prefers-reduced-motion: reduce)").matches;
  const small = window.innerWidth < 720;

  const renderer = new THREE.WebGLRenderer({ canvas: canvas, alpha: true, antialias: true });
  renderer.setPixelRatio(Math.min(window.devicePixelRatio || 1, 2));

  const scene = new THREE.Scene();
  const camera = new THREE.PerspectiveCamera(55, 1, 0.1, 100);
  camera.position.z = 15;

  const world = new THREE.Group();
  scene.add(world);

  // Background dust
  const dustCount = small ? 250 : 600;
  const dustPos = new Float32Array(dustCount * 3);
  for (let i = 0; i < dustCount; i++) {
    const r = 9 + Math.random() * 14;
    const theta = Math.random() * Math.PI * 2;
    const phi = Math.acos(2 * Math.random() - 1);
    dustPos[i * 3] = r * Math.sin(phi) * Math.cos(theta);
    dustPos[i * 3 + 1] = r * Math.sin(phi) * Math.sin(theta);
    dustPos[i * 3 + 2] = r * Math.cos(phi);
  }
  const dustGeo = new THREE.BufferGeometry();
  dustGeo.setAttribute("position", new THREE.BufferAttribute(dustPos, 3));
  const dust = new THREE.Points(dustGeo, new THREE.PointsMaterial({
    color: 0x6f94cc, size: 0.06, transparent: true, opacity: 0.6
  }));
  world.add(dust);

  // Wireframe core
  const core = new THREE.Mesh(
    new THREE.IcosahedronGeometry(3.2, 1),
    new THREE.MeshBasicMaterial({ color: 0x2ec4b6, wireframe: true, transparent: true, opacity: 0.18 })
  );
  world.add(core);

  // Employee nodes
  let nodes = new THREE.Group();
  world.add(nodes);

  function disposeGroup(group) {
    group.traverse(function (obj) {
      if (obj.geometry) obj.geometry.dispose();
      if (obj.material) obj.material.dispose();
    });
  }

  window.EMS.updateScene = function (employees) {
    world.remove(nodes);
    disposeGroup(nodes);
    nodes = new THREE.Group();

    const n = employees.length;
    const points = [];
    const radius = 6.4;
    const golden = Math.PI * (3 - Math.sqrt(5));

    for (let i = 0; i < n; i++) {
      const y = n === 1 ? 0 : 1 - (i / (n - 1)) * 2;
      const r = Math.sqrt(1 - y * y);
      const theta = golden * i;
      const p = new THREE.Vector3(Math.cos(theta) * r, y, Math.sin(theta) * r).multiplyScalar(radius);
      points.push(p);

      const color = new THREE.Color(window.EMS.deptColor(employees[i].department));
      const sphere = new THREE.Mesh(
        new THREE.SphereGeometry(0.2, 16, 16),
        new THREE.MeshBasicMaterial({ color: color })
      );
      sphere.position.copy(p);
      nodes.add(sphere);

      const halo = new THREE.Mesh(
        new THREE.SphereGeometry(0.42, 16, 16),
        new THREE.MeshBasicMaterial({ color: color, transparent: true, opacity: 0.16 })
      );
      halo.position.copy(p);
      nodes.add(halo);
    }

    // Connect people in the same department
    const lineVerts = [];
    for (let i = 0; i < n; i++) {
      for (let j = i + 1; j < n; j++) {
        if (employees[i].department === employees[j].department) {
          lineVerts.push(points[i].x, points[i].y, points[i].z, points[j].x, points[j].y, points[j].z);
        }
      }
    }
    if (lineVerts.length) {
      const lg = new THREE.BufferGeometry();
      lg.setAttribute("position", new THREE.Float32BufferAttribute(lineVerts, 3));
      nodes.add(new THREE.LineSegments(lg, new THREE.LineBasicMaterial({
        color: 0x8fbcff, transparent: true, opacity: 0.22
      })));
    }

    world.add(nodes);
  };

  // Pointer parallax
  let tx = 0, ty = 0;
  window.addEventListener("pointermove", function (e) {
    tx = (e.clientX / window.innerWidth - 0.5) * 0.8;
    ty = (e.clientY / window.innerHeight - 0.5) * 0.5;
  }, { passive: true });

  function resize() {
    const w = window.innerWidth, h = window.innerHeight;
    renderer.setSize(w, h, false);
    camera.aspect = w / h;
    camera.position.z = w < 720 ? 19 : 15;
    camera.updateProjectionMatrix();
  }
  window.addEventListener("resize", resize);
  resize();

  let running = true;
  document.addEventListener("visibilitychange", function () {
    running = !document.hidden;
    if (running) requestAnimationFrame(loop);
  });

  function loop() {
    if (!running) return;
    if (!reduceMotion) {
      world.rotation.y += 0.0014;
      core.rotation.x += 0.0008;
    }
    world.rotation.x += (ty - world.rotation.x) * 0.04;
    camera.position.x += (tx * 4 - camera.position.x) * 0.04;
    camera.lookAt(scene.position);
    renderer.render(scene, camera);
    requestAnimationFrame(loop);
  }
  loop();
})();
