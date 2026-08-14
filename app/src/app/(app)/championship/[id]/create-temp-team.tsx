import { useState } from "react";
import { Text, View } from "react-native";
import { router, Stack, useLocalSearchParams } from "expo-router";
import { Screen } from "@/components/ui/Screen";
import { TextField } from "@/components/ui/TextField";
import { Button } from "@/components/ui/Button";
import { useTheme } from "@/lib/design/theme";
import { messageForError } from "@/lib/errors/messages";
import { useCreateTemporaryTeamMutation } from "@/features/championship/queries";

interface PlayerRow {
  key: string;
  displayName: string;
  jerseyNumber: string;
}

function newRow(): PlayerRow {
  return { key: Math.random().toString(36).slice(2), displayName: "", jerseyNumber: "" };
}

export default function CreateTemporaryTeamScreen() {
  const theme = useTheme();
  const { id } = useLocalSearchParams<{ id: string }>();
  const createTemp = useCreateTemporaryTeamMutation(id);

  const [name, setName] = useState("");
  const [players, setPlayers] = useState<PlayerRow[]>([newRow(), newRow()]);
  const [formError, setFormError] = useState<string | null>(null);

  const updatePlayer = (key: string, patch: Partial<PlayerRow>) =>
    setPlayers((prev) => prev.map((p) => (p.key === key ? { ...p, ...patch } : p)));

  const removePlayer = (key: string) => setPlayers((prev) => prev.filter((p) => p.key !== key));

  const onSubmit = () => {
    setFormError(null);
    if (name.trim().length < 2) {
      setFormError("Informe o nome do time.");
      return;
    }
    const validPlayers = players.filter((p) => p.displayName.trim().length >= 2);
    if (validPlayers.length === 0) {
      setFormError("Adicione pelo menos um jogador com nome.");
      return;
    }

    createTemp.mutate(
      {
        name: name.trim(),
        players: validPlayers.map((p) => ({
          displayName: p.displayName.trim(),
          jerseyNumber: p.jerseyNumber ? Number(p.jerseyNumber) : undefined,
        })),
      },
      {
        onSuccess: () => router.back(),
        onError: (error) => setFormError(messageForError(error)),
      }
    );
  };

  return (
    <Screen scroll>
      <Stack.Screen options={{ headerShown: true, headerBackVisible: true, title: "Time avulso" }} />

      <Text style={[theme.typography.caption, { color: theme.colors.textMuted, marginBottom: 16 }]}>
        Cria o time e já inscreve o elenco informado — sem dono nem vínculo fora deste campeonato.
      </Text>

      <TextField label="Nome do time" value={name} onChangeText={setName} />

      <Text style={[theme.typography.label, { color: theme.colors.textMuted, marginBottom: 10, textTransform: "uppercase" }]}>
        Jogadores
      </Text>
      {players.map((p) => (
        <View
          key={p.key}
          style={{
            flexDirection: "row",
            alignItems: "flex-start",
            gap: 8,
            marginBottom: 4,
          }}
        >
          <View style={{ flex: 2 }}>
            <TextField label="Nome" value={p.displayName} onChangeText={(v) => updatePlayer(p.key, { displayName: v })} />
          </View>
          <View style={{ flex: 1 }}>
            <TextField
              label="Nº"
              keyboardType="number-pad"
              value={p.jerseyNumber}
              onChangeText={(v) => updatePlayer(p.key, { jerseyNumber: v })}
            />
          </View>
          <View style={{ marginTop: 22 }}>
            <Button label="×" variant="danger" onPress={() => removePlayer(p.key)} />
          </View>
        </View>
      ))}

      <View style={{ marginBottom: 16 }}>
        <Button label="Adicionar jogador" variant="secondary" onPress={() => setPlayers((prev) => [...prev, newRow()])} />
      </View>

      {formError ? (
        <Text style={[theme.typography.caption, { color: theme.colors.danger, marginBottom: 12 }]}>{formError}</Text>
      ) : null}

      <Button label="Criar time avulso" onPress={onSubmit} loading={createTemp.isPending} />
    </Screen>
  );
}
