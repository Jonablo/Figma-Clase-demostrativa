import { useEffect, useState } from 'react';
import { Alert, Button, StyleSheet, Text, View } from 'react-native';
import * as ExpoAppusage from '../modules/expo-appusage';

export default function DigitalPauseScreen() {
    const [hasOverlay, setHasOverlay] = useState(false);
    const [isMonitoring, setIsMonitoring] = useState(false);

    useEffect(() => {
        checkPermissions();
        setupListeners();
    }, []);

    const checkPermissions = async () => {
        const overlay = await ExpoAppusage.hasOverlayPermission();
        setHasOverlay(overlay);
    };

    const setupListeners = () => {
        // Listener de estrés
        const stressListener = ExpoAppusage.addStressListener((event) => {
            Alert.alert(
                '⚠️ Estrés Detectado',
                `Presión: ${event.pressure.toFixed(2)}\n¿Deseas tomar un descanso?`,
                [
                    { text: 'Cancelar', style: 'cancel' },
                    {
                        text: 'Pausar',
                        onPress: () => ExpoAppusage.forceInstantBlock('Toma un respiro 🧘')
                    }
                ]
            );
        });

        // Listener de bloqueo
        const blockListener = ExpoAppusage.addBlockListener((event) => {
            console.log('App bloqueada:', event.message);
        });

        return () => {
            stressListener.remove();
            blockListener.remove();
        };
    };

    const requestOverlay = async () => {
        await ExpoAppusage.requestOverlayPermission();
        setTimeout(checkPermissions, 1000);
    };

    const testBlock = async () => {
        await ExpoAppusage.forceInstantBlock(
            '🔒 Dispositivo Bloqueado\n\nToma un descanso de 5 minutos'
        );
    };

    const unblock = async () => {
        await ExpoAppusage.unblockDevice();
    };

    const startMonitoring = async () => {
        await ExpoAppusage.setBlockList({
            packages: [
                'com.instagram.android',
                'com.facebook.katana',
                'com.twitter.android'
            ],
            limitMinutes: 30
        });

        await ExpoAppusage.enableForceTyping(0.7);
        setIsMonitoring(true);
    };

    const stopMonitoring = async () => {
        await ExpoAppusage.stopBlockList();
        await ExpoAppusage.disableForceTyping();
        setIsMonitoring(false);
    };

    if (!hasOverlay) {
        return (
            <View style={styles.container}>
                <Text style={styles.title}>🔐 Digital Pause</Text>
                <Text style={styles.description}>
                    Necesitamos permiso para mostrar alertas de bloqueo
                </Text>
                <Button title="Otorgar Permiso" onPress={requestOverlay} />
            </View>
        );
    }

    return (
        <View style={styles.container}>
            <Text style={styles.title}>🔐 Digital Pause</Text>

            <View style={styles.section}>
                <Text style={styles.sectionTitle}>Control Manual</Text>
                <Button title="🔒 Bloquear Ahora" onPress={testBlock} />
                <Button title="🔓 Desbloquear" onPress={unblock} />
            </View>

            <View style={styles.section}>
                <Text style={styles.sectionTitle}>Monitoreo Automático</Text>
                {!isMonitoring ? (
                    <Button
                        title="▶️ Iniciar Monitoreo"
                        onPress={startMonitoring}
                        color="#4CAF50"
                    />
                ) : (
                    <Button
                        title="⏸️ Detener Monitoreo"
                        onPress={stopMonitoring}
                        color="#F44336"
                    />
                )}
            </View>
        </View>
    );
}

const styles = StyleSheet.create({
    container: {
        flex: 1,
        padding: 20,
        backgroundColor: '#fff',
    },
    title: {
        fontSize: 32,
        fontWeight: 'bold',
        marginBottom: 20,
        textAlign: 'center',
    },
    description: {
        fontSize: 16,
        marginBottom: 20,
        textAlign: 'center',
        color: '#666',
    },
    section: {
        marginVertical: 20,
        padding: 15,
        backgroundColor: '#f5f5f5',
        borderRadius: 10,
    },
    sectionTitle: {
        fontSize: 18,
        fontWeight: 'bold',
        marginBottom: 10,
    },
});