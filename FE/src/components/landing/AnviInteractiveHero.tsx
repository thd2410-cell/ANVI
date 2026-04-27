'use client';

import { Environment, useGLTF } from '@react-three/drei';
import { Canvas, useFrame } from '@react-three/fiber';
import { Suspense, useEffect, useMemo, useRef, useState, type MutableRefObject } from 'react';
import {
  Box3,
  CanvasTexture,
  DoubleSide,
  Euler,
  LinearFilter,
  Mesh,
  MeshBasicMaterial,
  MeshPhysicalMaterial,
  MeshStandardMaterial,
  Object3D,
  PlaneGeometry,
  SRGBColorSpace,
  Vector3,
  type Group
} from 'three';

function tunePhoneMaterials(root: Object3D) {
  root.traverse((child) => {
    if (!(child instanceof Mesh)) {
      return;
    }

    child.castShadow = true;
    child.receiveShadow = true;

    const materialName = Array.isArray(child.material) ? '' : child.material?.name ?? '';
    const name = `${child.name} ${materialName}`.toLowerCase();

    if (name.includes('frame') || name.includes('metal') || name.includes('bezel')) {
      child.material = new MeshPhysicalMaterial({
        color: '#DDE7F6',
        roughness: 0.2,
        metalness: 0.62,
        clearcoat: 0.78,
        clearcoatRoughness: 0.12
      });
      return;
    }

    const material = child.material;
    if (material instanceof MeshStandardMaterial || material instanceof MeshPhysicalMaterial) {
      material.roughness = Math.min(material.roughness ?? 0.42, 0.34);
      material.metalness = Math.max(material.metalness ?? 0.08, 0.14);
      material.needsUpdate = true;
    }
  });
}

function createPhoneScreenTexture() {
  const canvas = document.createElement('canvas');
  canvas.width = 1024;
  canvas.height = 2048;

  const context = canvas.getContext('2d');
  if (!context) {
    return null;
  }

  const radius = 120;
  context.beginPath();
  context.moveTo(radius, 0);
  context.lineTo(canvas.width - radius, 0);
  context.quadraticCurveTo(canvas.width, 0, canvas.width, radius);
  context.lineTo(canvas.width, canvas.height - radius);
  context.quadraticCurveTo(canvas.width, canvas.height, canvas.width - radius, canvas.height);
  context.lineTo(radius, canvas.height);
  context.quadraticCurveTo(0, canvas.height, 0, canvas.height - radius);
  context.lineTo(0, radius);
  context.quadraticCurveTo(0, 0, radius, 0);
  context.closePath();
  context.clip();

  const backgroundGradient = context.createLinearGradient(0, 0, canvas.width, canvas.height);
  backgroundGradient.addColorStop(0, '#020817');
  backgroundGradient.addColorStop(0.48, '#06224A');
  backgroundGradient.addColorStop(1, '#0A3A72');
  context.fillStyle = backgroundGradient;
  context.fillRect(0, 0, canvas.width, canvas.height);

  const glowGradient = context.createRadialGradient(
    canvas.width / 2,
    canvas.height / 2,
    20,
    canvas.width / 2,
    canvas.height / 2,
    420
  );
  glowGradient.addColorStop(0, 'rgba(186,230,253,0.18)');
  glowGradient.addColorStop(0.42, 'rgba(56,189,248,0.08)');
  glowGradient.addColorStop(1, 'rgba(2,8,23,0)');
  context.fillStyle = glowGradient;
  context.fillRect(0, 0, canvas.width, canvas.height);

  context.save();
  context.textAlign = 'center';
  context.textBaseline = 'middle';
  context.font = '900 220px sans-serif';
  context.shadowColor = 'rgba(224,242,254,0.46)';
  context.shadowBlur = 34;
  context.fillStyle = '#000000';
  context.fillText('ANVI', canvas.width / 2, canvas.height / 2);
  context.restore();

  const texture = new CanvasTexture(canvas);
  texture.colorSpace = SRGBColorSpace;
  texture.minFilter = LinearFilter;
  texture.magFilter = LinearFilter;
  texture.needsUpdate = true;
  return texture;
}

function PhoneModel() {
  const { scene } = useGLTF('/model/phone.glb');

  const model = useMemo(() => {
    const cloned = scene.clone(true);
    const bounds = new Box3().setFromObject(cloned);
    const size = bounds.getSize(new Vector3());
    const center = bounds.getCenter(new Vector3());
    const scale = 3.08 / Math.max(size.x, size.y, size.z);

    cloned.position.sub(center);
    cloned.scale.setScalar(scale);

    tunePhoneMaterials(cloned);

    return cloned;
  }, [scene]);

  return <primitive object={model} />;
}

function PhoneScreenOverlay() {
  const screenTexture = useMemo(() => createPhoneScreenTexture(), []);
  const material = useMemo(
    () =>
      screenTexture
        ? new MeshBasicMaterial({
            map: screenTexture,
            toneMapped: false,
            transparent: true,
            side: DoubleSide
          })
        : null,
    [screenTexture]
  );
  const geometry = useMemo(() => new PlaneGeometry(1.38, 3.015), []);

  if (!material) {
    return null;
  }

  return <mesh geometry={geometry} material={material} position={[0.101, 1.44, 0]} rotation={[0, Math.PI / 2, 0]} />;
}

function InteractivePhone({ progressRef }: { progressRef: MutableRefObject<number> }) {
  const groupRef = useRef<Group>(null);
  const baseYRotation = -1.6;
  const targetRotation = useRef(new Euler(0.01, baseYRotation, -0.01));
  const maxYRotation = baseYRotation + Math.PI * 2;

  useFrame((_, delta) => {
    const group = groupRef.current;
    if (!group) {
      return;
    }

    const progress = progressRef.current;
    const rotationProgress = Math.max(0, (progress - 0.18) / 0.82);
    targetRotation.current.x = 0.01 + 0.02 * rotationProgress;
    targetRotation.current.y = baseYRotation + (maxYRotation - baseYRotation) * rotationProgress;
    targetRotation.current.z = -0.01 + 0.01 * rotationProgress;

    const blend = Math.min(delta * 7, 1);
    group.rotation.x += (targetRotation.current.x - group.rotation.x) * blend;
    group.rotation.y += (targetRotation.current.y - group.rotation.y) * blend;
    group.rotation.z += (targetRotation.current.z - group.rotation.z) * blend;
  });

  return (
    <group ref={groupRef} position={[0, -0.88, 0]} rotation={[0.01, baseYRotation, -0.01]} scale={0.8}>
      <PhoneModel />
      <PhoneScreenOverlay />
    </group>
  );
}

function PhoneCanvas({ progressRef }: { progressRef: MutableRefObject<number> }) {
  return (
    <Canvas
      camera={{ position: [0, 0.02, 7.5], fov: 36 }}
      dpr={[1, 1.6]}
      gl={{ alpha: true, antialias: true }}
      style={{ background: 'transparent' }}
      onCreated={({ gl, scene }) => {
        gl.setClearColor(0x000000, 0);
        scene.background = null;
      }}
    >
      <ambientLight intensity={0.92} />
      <directionalLight position={[3.8, 4.4, 6.2]} intensity={2} />
      <pointLight position={[-2.8, 1.5, 3.2]} color="#87CEFA" intensity={1.02} />
      <pointLight position={[2.3, -1.1, 2.9]} color="#FFFFFF" intensity={0.52} />
      <Environment preset="city" environmentIntensity={0.38} />
      <InteractivePhone progressRef={progressRef} />
    </Canvas>
  );
}

export function AnviInteractiveHero({ onLoginClick }: { onLoginClick: () => void }) {
  const progressRef = useRef(0);
  const targetProgressRef = useRef(0);
  const [progress, setProgress] = useState(0);

  useEffect(() => {
    const handleWheel = (event: WheelEvent) => {
      event.preventDefault();
      const next = targetProgressRef.current + event.deltaY * 0.00055;
      targetProgressRef.current = Math.min(1, Math.max(0, next));
    };

    let frameId = 0;
    const animateProgress = () => {
      progressRef.current += (targetProgressRef.current - progressRef.current) * 0.08;
      if (Math.abs(targetProgressRef.current - progressRef.current) < 0.0005) {
        progressRef.current = targetProgressRef.current;
      }
      setProgress(progressRef.current);
      frameId = window.requestAnimationFrame(animateProgress);
    };

    window.addEventListener('wheel', handleWheel, { passive: false });
    frameId = window.requestAnimationFrame(animateProgress);

    return () => {
      window.removeEventListener('wheel', handleWheel);
      window.cancelAnimationFrame(frameId);
    };
  }, []);

  const introProgress = Math.min(progress / 0.18, 1);

  return (
    <section className="relative min-h-screen overflow-hidden bg-[#020817] text-white">
      <div className="absolute inset-0 bg-[radial-gradient(circle_at_20%_10%,rgba(37,99,235,0.18),transparent_28%),radial-gradient(circle_at_80%_20%,rgba(14,165,233,0.12),transparent_24%),linear-gradient(180deg,#020817_0%,#071220_48%,#020817_100%)]" />
      <div className="pointer-events-none absolute inset-0 bg-[linear-gradient(90deg,rgba(255,255,255,0.04)_1px,transparent_1px),linear-gradient(180deg,rgba(255,255,255,0.04)_1px,transparent_1px)] bg-[size:84px_84px] opacity-[0.08]" />
      <div className="pointer-events-none absolute inset-0 bg-black" style={{ opacity: 1 - introProgress }} />

      <div className="relative mx-auto grid min-h-screen max-w-7xl items-center gap-12 px-5 py-16 md:px-8 lg:grid-cols-[0.92fr_1.08fr]">
        <div className="space-y-6">
          <p className="text-xs font-semibold uppercase tracking-[0.32em] text-sky-300/80">ANVI / AI EXAM INTEGRITY PLATFORM</p>
          <h1 className="text-4xl font-semibold tracking-tight md:text-6xl">안봐도 비디오.</h1>
          <p className="max-w-xl text-sm leading-7 text-slate-300 md:text-base">
            시험 영상을 AI가 분석해 이상행동과 핵심 이벤트만 빠르게 파악할 수 있는 AI 감독 경험을 제공합니다.
          </p>
          <div className="flex flex-wrap gap-3">
            <button
              type="button"
              onClick={onLoginClick}
              className="rounded-full bg-white px-5 py-3 text-sm font-semibold text-slate-900 transition hover:bg-slate-100"
            >
              로그인
            </button>
            <button type="button" className="rounded-full border border-white/20 px-5 py-3 text-sm font-semibold text-white">
              관리자 웹 미리보기
            </button>
          </div>
        </div>

        <div className="relative flex min-h-[28rem] items-center justify-center">
          <div className="pointer-events-none absolute left-1/2 top-1/2 h-[30rem] w-[30rem] -translate-x-1/2 -translate-y-1/2 rounded-full bg-[radial-gradient(circle,rgba(56,189,248,0.16)_0%,rgba(31,95,151,0.08)_28%,rgba(2,11,24,0)_72%)] blur-3xl" />
          <div className="relative h-[58vh] w-full max-w-[340px] sm:max-w-[420px] md:h-[82vh] md:max-w-[620px]">
            <div className="pointer-events-none absolute bottom-[12%] left-1/2 h-24 w-[72%] -translate-x-1/2 rounded-full bg-[#020E1D] blur-2xl" />
            <Suspense fallback={<div className="h-full w-full" />}>
              <PhoneCanvas progressRef={progressRef} />
            </Suspense>
          </div>
        </div>
      </div>
    </section>
  );
}

useGLTF.preload('/model/phone.glb');
