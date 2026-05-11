<template>
  <div>
    <h1>Homepage</h1>

    <router-link to="/create">
      <Button label="Create Election" />
    </router-link>

    <router-link to="/inputs">
      <Button label="View Inputs" />
    </router-link>

    <router-link to="/electionList">
      <Button label="View Elections" />
    </router-link>
  </div>
</template>
