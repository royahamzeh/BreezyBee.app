package com.roya.royawetter

data class City(
	val name: String,
	val latitude: Double,
	val longitude: Double
)

object Cities {
	val all: List<City> = listOf(
		// German Cities
		City("Berlin", 52.52, 13.41),
		City("Munich", 48.1351, 11.5820),
		City("Hamburg", 53.5511, 9.9937),
		City("Frankfurt", 50.1109, 8.6821),
		City("Cologne", 50.9375, 6.9603),
		City("Stuttgart", 48.7758, 9.1829),
		City("Düsseldorf", 51.2277, 6.7735),
		City("Dortmund", 51.5136, 7.4653),
		City("Essen", 51.4556, 7.0116),
		City("Leipzig", 51.3397, 12.3731),
		City("Dresden", 51.0504, 13.7373),
		City("Hannover", 52.3759, 9.7320),
		City("Nuremberg", 49.4521, 11.0767),
		City("Duisburg", 51.4344, 6.7623),
		City("Bochum", 51.4818, 7.2162),
		City("Wuppertal", 51.2562, 7.1508),
		City("Bielefeld", 52.0200, 8.5323),
		City("Bonn", 50.7374, 7.0982),
		City("Münster", 51.9607, 7.6261),
		City("Karlsruhe", 49.0069, 8.4037),
		City("Mannheim", 49.4875, 8.4660),
		City("Augsburg", 48.3668, 10.8987),
		City("Wiesbaden", 50.0826, 8.2400),
		City("Gelsenkirchen", 51.5177, 7.0857),
		City("Mönchengladbach", 51.2004, 6.4428),
		City("Braunschweig", 52.2689, 10.5268),
		City("Chemnitz", 50.8321, 12.9208),
		City("Kiel", 54.3233, 10.1228),
		City("Aachen", 50.7753, 6.0839),
		City("Halle", 51.4825, 11.9699),
		// International Cities
		City("London", 51.5074, -0.1278),
		City("Tehran", 35.6892, 51.3890),
		City("Bangkok", 13.7563, 100.5018),
		City("Paris", 48.8566, 2.3522),
		City("New York", 40.7128, -74.0060),
		City("Tokyo", 35.6895, 139.6917),
		City("Sydney", -33.8688, 151.2093)
	)

	val default: City = all.first { it.name == "Berlin" }
}




